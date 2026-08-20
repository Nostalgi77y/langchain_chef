package com.aichef.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** 调用 Python RAG。任何网络或解析故障均降级为空结果，不阻断私厨主流程。 */
@Service
public class RagClient {
    private final RestClient client;
    private final boolean enabled;
    private final int topK;

    public RagClient(@Value("${chef.rag.base-url:http://127.0.0.1:8001}") String baseUrl,
                     @Value("${chef.rag.enabled:true}") boolean enabled,
                     @Value("${chef.rag.top-k:5}") int topK,
                     @Value("${chef.rag.connect-timeout-ms:1500}") int connectTimeout,
                     @Value("${chef.rag.read-timeout-ms:5000}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.enabled = enabled;
        this.topK = topK;
    }

    public RagResult retrieve(String query) {
        if (!enabled || query == null || query.isBlank()) return RagResult.unavailable("RAG 未启用或查询为空");
        try {
            RagResult response = client.post().uri("/retrieve")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("query", query, "top_k", topK))
                    .retrieve().body(RagResult.class);
            return response == null ? RagResult.unavailable("RAG 返回空响应") : response;
        } catch (Exception e) {
            return RagResult.unavailable("RAG_UNAVAILABLE: " + safeMessage(e));
        }
    }

    private static String safeMessage(Exception e) {
        String message = e.getMessage();
        return message == null || message.isBlank() ? e.getClass().getSimpleName() : message;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RagResult(boolean success, String query, List<RagDocument> documents, String message) {
        public RagResult {
            documents = documents == null ? List.of() : List.copyOf(documents);
        }
        static RagResult unavailable(String message) { return new RagResult(false, "", List.of(), message); }
        public boolean hasKnowledge() { return success && !documents.isEmpty(); }
        public String asPromptContext() {
            if (!hasKnowledge()) return "没有检索到足够相关的知识（" + message + "）";
            StringBuilder out = new StringBuilder();
            for (RagDocument doc : documents) {
                out.append("[知识来源：").append(doc.fileName()).append(" / ").append(doc.chunkId())
                        .append(" / score=").append(doc.score()).append("]\n").append(doc.content()).append("\n\n");
            }
            return out.toString();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RagDocument(@JsonProperty("file_name") String fileName,
                              @JsonProperty("chunk_id") String chunkId,
                              @JsonProperty("file_type") String fileType,
                              String content, Double score) {}
}
