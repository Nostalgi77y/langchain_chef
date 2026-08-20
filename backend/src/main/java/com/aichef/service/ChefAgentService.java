package com.aichef.service;

import com.aichef.model.ChefResponse;
import com.aichef.tool.TavilySearchTool;
import com.aichef.conversation.ConversationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.*;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;

@Service
public class ChefAgentService {
    private static final String SYSTEM = """
        你是一名严谨的私人厨师智能体。必须严格执行：
        1. 识别和评估食材：照片中辨识全部可见食材，仅基于外观谨慎评估新鲜度与估算用量；无法确认就明确写“无法仅凭照片确认”。
        2. 智能食谱检索：必须先调用 webSearch 工具，以当前可用食材为核心搜索真实菜谱。只有工具明确返回 SEARCH_UNAVAILABLE 才允许基于常识生成，并在 safetyNote 说明。
        3. 多维评分：营养分 0-100；难度友好分 0-100（越简单分越高）；总分=营养分*0.6+难度友好分*0.4，按总分降序，推荐 3 道。
        4. 只输出一个合法 JSON 对象，不要 Markdown、不要代码围栏、不要额外文字。字段必须严格为：
        {"ingredients":[{"name":"","freshness":"新鲜/一般/需谨慎/无法判断","estimatedAmount":"","observation":""}],
        "recipes":[{"name":"","description":"","nutritionScore":0,"difficultyScore":0,"totalScore":0,"cookingTime":"","difficulty":"简单/中等/进阶","ingredients":[""],"steps":[""],"recommendation":"","imageUrl":"必须优先使用搜索结果图片URL，没有则空字符串","sourceUrl":"搜索来源URL"}],
        "safetyNote":"食品安全提醒"}
        不得编造搜索来源。涉及变质风险时明确建议丢弃。输出简体中文。
        """;
    private final Agent agent;
    private final ObjectMapper mapper;
    private final TavilySearchTool searchTool;
    private final RagClient ragClient;
    private final ConversationService conversations;
    interface Agent { String chat(UserMessage message); }
    public ChefAgentService(ChatModel model, TavilySearchTool tool, RagClient ragClient, ObjectMapper mapper, ConversationService conversations) {
        this.agent = AiServices.builder(Agent.class).chatModel(model).tools(tool).systemMessageProvider(id -> SYSTEM).build();
        this.mapper = mapper;
        this.searchTool = tool;
        this.ragClient = ragClient;
        this.conversations = conversations;
    }
    public ChefResponse analyze(String conversationId, String ingredientText, String preferences, MultipartFile image) throws Exception {
        if ((ingredientText == null || ingredientText.isBlank()) && (image == null || image.isEmpty())) throw new IllegalArgumentException("请提供食材清单或照片");
        String searchQuery = (ingredientText == null || ingredientText.isBlank() ? "家庭常见新鲜食材" : ingredientText.trim()) + " 菜谱 做法 营养";
        RagClient.RagResult ragResult = ragClient.retrieve(searchQuery + " 食品安全 保存 搭配 " + safe(preferences));
        String searchEvidence = searchTool.webSearch(searchQuery);
        String prompt = "用户食材清单：" + safe(ingredientText) + "\n偏好与约束：" + safe(preferences)
                + "\n本会话最近记忆（用于理解用户连续补充的食材与偏好）：\n" + conversations.recentMemory(conversationId)
                + "\n私有 RAG 知识库证据（只使用与当前问题相关的内容；不足时不要强行引用）：\n" + ragResult.asPromptContext()
                + "\nweb_search 已返回以下真实检索证据。只能使用其中真实存在的 sourceUrl 与 imageUrl；如照片识别出了清单未写的核心食材，可再次调用 webSearch。\n"
                + searchEvidence + "\n请立即按既定流程执行。";
        List<Content> contents = new ArrayList<>(); contents.add(TextContent.from(prompt));
        if (image != null && !image.isEmpty()) {
            String mime = Optional.ofNullable(image.getContentType()).orElse("image/jpeg");
            contents.add(ImageContent.from(Base64.getEncoder().encodeToString(image.getBytes()), mime));
        }
        String raw = null;
        RuntimeException lastFailure = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                raw = agent.chat(UserMessage.from(contents));
                if (raw != null && !raw.isBlank()) break;
            } catch (RuntimeException e) {
                lastFailure = e;

                System.err.println("===== AI 调用失败，第 " + attempt + " 次 =====");
                e.printStackTrace();
            }
            if (attempt < 3) {
                try { Thread.sleep(attempt * 1500L); } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("AI 请求已中断，请重试", e);
                }
            }
        }
        if (raw == null || raw.isBlank()) {
            throw new AiUpstreamException("AI 模型连接暂时不稳定，请稍后重试", lastFailure);
        }
        String json = raw.replaceFirst("(?s)^.*?\\{", "{").replaceFirst("(?s)\\}[^}]*$", "}");
        // 部分 OpenAI 兼容模型偶尔会在数组对象边界多输出一个引号，做窄范围容错。
        json = json.replaceAll("\\}\\s*,\\s*\"\\{\\s*\"", "},{\"");
        ChefResponse result = mapper.readValue(json, ChefResponse.class);
        if (result.recipes() == null || result.recipes().isEmpty()) throw new IllegalStateException("模型未返回有效菜谱");
        List<ChefResponse.Recipe> verified = result.recipes().stream().map(r -> new ChefResponse.Recipe(
                r.name(), r.description(), r.nutritionScore(), r.difficultyScore(), r.totalScore(), r.cookingTime(),
                r.difficulty(), r.ingredients(), r.steps(), r.recommendation(),
                isVerified(r.imageUrl(), searchEvidence) ? r.imageUrl() : "",
                isVerified(r.sourceUrl(), searchEvidence) ? r.sourceUrl() : ""
        )).sorted(Comparator.comparing(ChefResponse.Recipe::totalScore, Comparator.nullsLast(Comparator.reverseOrder()))).toList();
        List<ChefResponse.KnowledgeSource> knowledgeSources = ragResult.documents().stream()
                .map(d -> new ChefResponse.KnowledgeSource(d.fileName(), d.chunkId(), d.content(), d.score())).toList();
        ChefResponse response = new ChefResponse(result.ingredients(), verified, result.safetyNote(), knowledgeSources);
        if (conversationId != null && !conversationId.isBlank()) conversations.saveTurn(conversationId, ingredientText, response);
        return response;
    }
    private boolean isVerified(String url, String evidence) { return url != null && !url.isBlank() && evidence.contains(url); }
    private String safe(String text) { return text == null || text.isBlank() ? "未提供" : text.trim(); }

    public static class AiUpstreamException extends RuntimeException {
        public AiUpstreamException(String message, Throwable cause) { super(message, cause); }
    }
}
