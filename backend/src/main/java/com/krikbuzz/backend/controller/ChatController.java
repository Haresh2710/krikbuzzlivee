
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.ChatMessageRequest;
import com.krikbuzz.backend.model.ChatMessage;
import com.krikbuzz.backend.service.ChatService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{matchId}/chat")
@CrossOrigin(origins = {"http://localhost:5173", "https://krikbuzz-live-direct.vercel.app"})
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ResponseEntity<?> sendMessage(
            @PathVariable String matchId,
            @Valid @RequestBody ChatMessageRequest request
    ) {

        try {
            ChatMessage savedMessage =
                    chatService.sendMessage(matchId, request);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(savedMessage);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of(
                            "message",
                            exception.getMessage()
                    ));
        }
    }

    @GetMapping
    public List<ChatMessage> getMessages(
            @PathVariable String matchId
    ) {
        return chatService.getMessages(matchId);
    }
}
