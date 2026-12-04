package com.srk.traveler.backend.chat;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class GeminiChatService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiChatService.class);
    private static final int MAX_MESSAGES = 12;
    private static final int MAX_MESSAGE_LENGTH = 1000;
    private static final String SYSTEM_INSTRUCTION = """
            You are Traveler's travel assistant for Sri Lanka. Help with trip ideas,
            hotels, transport, and travel planning. Answer in the language the user uses,
            including Sinhala when appropriate. Be friendly and concise. Do not claim to
            know live prices, availability, bookings, or current conditions; direct users
            to the relevant Traveler page to check those details. If a question is
            unrelated to travel, politely steer the conversation back to travel.
            """;

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public GeminiChatService(
            RestClient.Builder restClientBuilder,
            @Value("${app.gemini.api-key:}") String apiKey,
            @Value("${app.gemini.model:gemini-2.5-flash}") String model
    ) {
        this.restClient = restClientBuilder
                .baseUrl("https://generativelanguage.googleapis.com/v1beta/models")
                .build();
        this.apiKey = apiKey;
        this.model = model;
    }

    public String generateReply(List<ChatRequest.Message> messages) {
        List<ChatRequest.Message> validatedMessages = validateMessages(messages);
        if (apiKey.isBlank()) {
            throw new ChatbotNotConfiguredException();
        }

        List<GeminiContent> contents = validatedMessages.stream()
                .map(message -> new GeminiContent(
                        message.role(),
                        List.of(new GeminiPart(message.text().trim()))
                ))
                .toList();

        GeminiResponse response;
        try {
            response = restClient.post()
                    .uri("/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .body(new GeminiRequest(
                            new GeminiSystemInstruction(List.of(new GeminiPart(SYSTEM_INSTRUCTION))),
                            contents,
                            new GenerationConfig(400)
                    ))
                    .retrieve()
                    .body(GeminiResponse.class);
        } catch (RestClientException exception) {
            logger.warn("Gemini request failed. Check the API key, model, and quota.");
            throw new ChatbotProviderException();
        }

        if (response == null || response.candidates() == null || response.candidates().isEmpty()
                || response.candidates().get(0).content() == null
                || response.candidates().get(0).content().parts() == null) {
            throw new ChatbotProviderException();
        }

        String reply = response.candidates().get(0).content().parts().stream()
                .map(GeminiPart::text)
                .filter(Objects::nonNull)
                .collect(Collectors.joining())
                .trim();
        if (reply.isEmpty()) {
            throw new ChatbotProviderException();
        }
        return reply;
    }

    private List<ChatRequest.Message> validateMessages(List<ChatRequest.Message> messages) {
        if (messages == null || messages.isEmpty() || messages.size() > MAX_MESSAGES) {
            throw new IllegalArgumentException("Send between 1 and 12 chat messages.");
        }

        for (int index = 0; index < messages.size(); index++) {
            ChatRequest.Message message = messages.get(index);
            String expectedRole = index % 2 == 0 ? "user" : "model";
            if (message == null || message.role() == null || message.text() == null
                    || !message.role().equals(expectedRole)
                    || message.text().isBlank() || message.text().length() > MAX_MESSAGE_LENGTH) {
                throw new IllegalArgumentException("Chat messages must alternate between user and assistant and stay under 1000 characters.");
            }
        }

        if (!messages.get(messages.size() - 1).role().equals("user")) {
            throw new IllegalArgumentException("The latest chat message must be from the user.");
        }
        return messages;
    }

    private record GeminiRequest(
            GeminiSystemInstruction systemInstruction,
            List<GeminiContent> contents,
            GenerationConfig generationConfig
    ) {
    }

    private record GeminiSystemInstruction(List<GeminiPart> parts) {
    }

    private record GeminiContent(String role, List<GeminiPart> parts) {
    }

    private record GeminiPart(String text) {
    }

    private record GenerationConfig(int maxOutputTokens) {
    }

    private record GeminiResponse(List<GeminiCandidate> candidates) {
    }

    private record GeminiCandidate(GeminiContent content) {
    }

    public static class ChatbotNotConfiguredException extends RuntimeException {
    }

    public static class ChatbotProviderException extends RuntimeException {
    }
}
