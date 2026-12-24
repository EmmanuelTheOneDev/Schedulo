package com.schedulo.modules.ai.clients;

import com.schedulo.common.exceptions.AiServiceException;
import com.schedulo.modules.ai.data.models.AiMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Unit tests for the RestClient-based chat adapter using a mocked HTTP server. */
class OpenCodeAiChatClientTest {
    private RestClient.Builder builder;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
    }

    private OpenCodeAiChatClient client(String apiKey) {
        // timeoutSeconds=0 leaves the mocked request factory from MockRestServiceServer in place.
        return new OpenCodeAiChatClient(builder, "https://opencode.ai/inference/go/", apiKey,
                "deepseek-v4.1-flash", "/openai/v1/chat/completions", 0);
    }

    @Test
    void chat_sendsModelMessagesAndHeaders_andReturnsContent() {
        server.expect(requestTo("https://opencode.ai/inference/go/openai/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-key"))
                .andExpect(header("x-opencode-session", "session-1"))
                .andExpect(header(HttpHeaders.USER_AGENT, "Schedulo/1.0"))
                .andExpect(jsonPath("$.model").value("deepseek-v4.1-flash"))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[1].content").value("Hi"))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"{\\"reply\\":\\"Hello!\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        String content = client("test-key").chat("session-1", List.of(
                new AiMessage("system", "You are a booking assistant"),
                new AiMessage("user", "Hi")));

        assertEquals("{\"reply\":\"Hello!\"}", content);
        server.verify();
    }

    @Test
    void chat_requestsJsonObjectFormatWithDefaultTemperature() {
        server.expect(requestTo("https://opencode.ai/inference/go/openai/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.temperature").value(0.3))
                .andExpect(jsonPath("$.response_format.type").value("json_object"))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"{\\"reply\\":\\"Hello!\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        String content = client("test-key").chat("session-1", List.of(new AiMessage("user", "Hi")));

        assertEquals("{\"reply\":\"Hello!\"}", content);
        server.verify();
    }

    @Test
    void chat_usesConfiguredTemperatureAndOmitsBlankResponseFormat() {
        server.expect(requestTo("https://opencode.ai/inference/go/openai/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.temperature").value(0.4))
                .andExpect(jsonPath("$.response_format").doesNotExist())
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"{\\"reply\\":\\"Hello!\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));

        OpenCodeAiChatClient configured = new OpenCodeAiChatClient(builder,
                "https://opencode.ai/inference/go", "test-key", "deepseek-v4.1-flash",
                "/openai/v1/chat/completions", 0, 0.4, "  ");
        String content = configured.chat("session-1", List.of(new AiMessage("user", "Hi")));

        assertEquals("{\"reply\":\"Hello!\"}", content);
        server.verify();
    }

    @Test
    void chat_withoutApiKey_throwsAiServiceException() {
        assertThrows(AiServiceException.class,
                () -> client("  ").chat("session-1", List.of(new AiMessage("user", "Hi"))));
        server.verify();
    }

    @Test
    void chat_whenProviderReturnsServerError_throwsAiServiceException() {
        server.expect(requestTo("https://opencode.ai/inference/go/openai/v1/chat/completions"))
                .andRespond(withServerError());

        assertThrows(AiServiceException.class,
                () -> client("test-key").chat("session-1", List.of(new AiMessage("user", "Hi"))));
        server.verify();
    }

    @Test
    void chat_whenProviderReturnsEmptyContent_throwsAiServiceException() {
        server.expect(requestTo("https://opencode.ai/inference/go/openai/v1/chat/completions"))
                .andRespond(withSuccess("{\"choices\":[]}", MediaType.APPLICATION_JSON));

        assertThrows(AiServiceException.class,
                () -> client("test-key").chat("session-1", List.of(new AiMessage("user", "Hi"))));
        server.verify();
    }
}
