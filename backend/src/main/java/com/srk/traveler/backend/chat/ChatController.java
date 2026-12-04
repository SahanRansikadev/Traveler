package com.srk.traveler.backend.chat;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final GeminiChatService chatService;

    public ChatController(GeminiChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ResponseEntity<?> chat(@RequestBody(required = false) ChatRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Send a chat message to continue."));
        }

        try {
            return ResponseEntity.ok(new ChatResponse(chatService.generateReply(request.messages())));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        } catch (GeminiChatService.ChatbotNotConfiguredException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("message", "The travel assistant is not configured yet."));
        } catch (GeminiChatService.ChatbotProviderException exception) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("message", "The travel assistant is temporarily unavailable. Please try again."));
        }
    }

    public record ChatResponse(String reply) {
    }
}
