package com.schedulo.modules.ai.clients;

import com.schedulo.common.exceptions.AiServiceException;
import com.schedulo.common.utils.AiMappers;
import com.schedulo.modules.ai.data.models.AiMessage;
import com.schedulo.modules.ai.ports.AiChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** OpenAI-compatible chat client backed by Spring RestClient; provider is selected by environment. */
@Component
public class OpenCodeAiChatClient implements AiChatClient {
    // ADDED for AI reliability: defaults used by the convenience constructor and configuration.
    public static final double DEFAULT_TEMPERATURE = 0.3;
    public static final String DEFAULT_RESPONSE_FORMAT = "json_object";

    private final RestClient.Builder restClientBuilder;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final String completionsPath;
    private final int timeoutSeconds;
    private final double temperature;
    private final String responseFormat;

    @Autowired
    public OpenCodeAiChatClient(
            RestClient.Builder restClientBuilder,
            @Value("${ai.base-url:https://opencode.ai/inference/go}") String baseUrl,
            @Value("${ai.api-key:}") String apiKey,
            @Value("${ai.model:deepseek-v4.1-flash}") String model,
            @Value("${ai.chat-completions-path:/openai/v1/chat/completions}") String completionsPath,
            @Value("${ai.timeout-seconds:20}") int timeoutSeconds,
            @Value("${ai.temperature:0.3}") double temperature,
            @Value("${ai.response-format:json_object}") String responseFormat) {
        this.restClientBuilder = restClientBuilder;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.completionsPath = completionsPath;
        this.timeoutSeconds = timeoutSeconds;
        this.temperature = temperature;
        this.responseFormat = responseFormat;
    }

    // ADDED: keeps the original six-argument construction (used by tests) on the safe defaults.
    public OpenCodeAiChatClient(
            RestClient.Builder restClientBuilder,
            String baseUrl,
            String apiKey,
            String model,
            String completionsPath,
            int timeoutSeconds) {
        this(restClientBuilder, baseUrl, apiKey, model, completionsPath, timeoutSeconds,
                DEFAULT_TEMPERATURE, DEFAULT_RESPONSE_FORMAT);
    }

    @Override
    public String chat(String sessionId, List<AiMessage> messages) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiServiceException("AI_API_KEY is not configured on the backend");
        }

        RestClient.Builder clientBuilder = restClientBuilder;
        if (timeoutSeconds > 0) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(timeoutSeconds * 1000);
            factory.setReadTimeout(timeoutSeconds * 1000);
            clientBuilder = clientBuilder.requestFactory(factory);
        }

        String normalizedBase = baseUrl.replaceAll("/+$", "");
        String normalizedPath = completionsPath.startsWith("/") ? completionsPath : "/" + completionsPath;

        // OpenCode Go requires a stable session header and an identifying user agent.
        RestClient client = clientBuilder
                .baseUrl(normalizedBase)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("User-Agent", "Schedulo/1.0")
                .defaultHeader("x-opencode-session", sessionId == null ? "" : sessionId)
                .build();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages.stream()
                .map(message -> Map.of("role", message.getRole(), "content", message.getContent()))
                .toList());
        body.put("temperature", temperature);
        body.put("max_tokens", 700);
        // ADDED for AI reliability: ask the provider for a JSON object so replies stay parseable.
        if (responseFormat != null && !responseFormat.isBlank()) {
            body.put("response_format", Map.of("type", responseFormat.trim()));
        }

        try {
            String rawBody = client.post()
                    .uri(normalizedPath)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return AiMappers.parseChatResponse(rawBody);
        } catch (IllegalArgumentException exception) {
            throw new AiServiceException(exception.getMessage(), exception);
        } catch (RestClientException exception) {
            throw new AiServiceException("AI provider request failed", exception);
        }
    }
}
