package com.aichef.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.http.client.spring.restclient.SpringRestClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Duration;
import java.util.Map;

@Configuration
public class AiConfig {
    @Bean
    ChatModel chefChatModel(@Value("${chef.model.api-key}") String apiKey,
                            @Value("${chef.model.base-url}") String baseUrl,
                            @Value("${chef.model.name}") String modelName,
                            @Value("${chef.model.timeout-seconds:55}") long timeoutSeconds) {
        return OpenAiChatModel.builder().httpClientBuilder(SpringRestClient.builder())
                .apiKey(apiKey).baseUrl(baseUrl).modelName(modelName)
                .temperature(0.25).timeout(Duration.ofSeconds(timeoutSeconds)).maxRetries(0)
                .maxTokens(2500).customParameters(Map.of("enable_thinking", false))
                .logRequests(false).logResponses(false).build();
    }
}
