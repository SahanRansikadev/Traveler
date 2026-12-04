package com.srk.traveler.backend.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiChatServiceTests {

    @Test
    void sendsConversationToGeminiAndReturnsItsReply() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(
                        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andRespond(withSuccess(
                        """
                                {"candidates":[{"content":{"parts":[{"text":"Visit Kandy."}]}}]}
                                """,
                        MediaType.APPLICATION_JSON
                ));

        GeminiChatService service = new GeminiChatService(builder, "test-key", "gemini-2.5-flash");

        assertEquals("Visit Kandy.", service.generateReply(List.of(
                new ChatRequest.Message("user", "Where should I go?")
        )));
        server.verify();
    }

    @Test
    void rejectsRequestsWithoutUserAsTheLatestMessage() {
        GeminiChatService service = new GeminiChatService(
                RestClient.builder(), "test-key", "gemini-2.5-flash");

        assertThrows(IllegalArgumentException.class, () -> service.generateReply(List.of(
                new ChatRequest.Message("model", "Hello.")
        )));
    }

    @Test
    void doesNotCallGeminiWithoutAnApiKey() {
        GeminiChatService service = new GeminiChatService(
                RestClient.builder(), "", "gemini-2.5-flash");

        assertThrows(GeminiChatService.ChatbotNotConfiguredException.class,
                () -> service.generateReply(List.of(new ChatRequest.Message("user", "Hello."))));
    }
}
