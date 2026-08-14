package com.aichef.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.*;

@Component
public class TavilySearchTool {
    private final RestClient client = RestClient.create("https://api.tavily.com");
    private final ObjectMapper mapper;
    private final String apiKey;
    public TavilySearchTool(ObjectMapper mapper, @Value("${chef.tavily-api-key}") String apiKey) { this.mapper = mapper; this.apiKey = apiKey; }

    @Tool("必须优先调用的菜谱网络搜索工具。根据可用食材搜索真实可行的菜谱，并返回来源和图片。")
    public String webSearch(String query) {
        if (apiKey == null || apiKey.isBlank()) return "SEARCH_UNAVAILABLE: TAVILY_API_KEY 未配置";
        Map<String,Object> body = new LinkedHashMap<>();
        body.put("api_key", apiKey); body.put("query", query); body.put("topic", "general");
        body.put("search_depth", "advanced"); body.put("max_results", 6); body.put("include_images", true);
        body.put("include_image_descriptions", true); body.put("include_answer", false); body.put("include_raw_content", false);
        try {
            JsonNode root = client.post().uri("/search").contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
            List<Map<String,Object>> compact = new ArrayList<>();
            if (root != null) for (JsonNode item : root.path("results")) {
                Map<String,Object> row = new LinkedHashMap<>();
                row.put("title", item.path("title").asText()); row.put("url", item.path("url").asText());
                row.put("content", item.path("content").asText()); compact.add(row);
            }
            List<String> images = new ArrayList<>();
            if (root != null) for (JsonNode image : root.path("images")) images.add(image.isTextual() ? image.asText() : image.path("url").asText());
            return mapper.writeValueAsString(Map.of("results", compact, "images", images));
        } catch (Exception e) { return "SEARCH_UNAVAILABLE: " + e.getMessage(); }
    }
}

