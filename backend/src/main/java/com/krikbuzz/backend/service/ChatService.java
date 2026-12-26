
package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.ChatMessageRequest;
import com.krikbuzz.backend.model.ChatMessage;
import com.krikbuzz.backend.repository.ChatMessageRepository;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ChatService {

    private final ChatMessageRepository chatRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatService(
            ChatMessageRepository chatRepository,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.chatRepository = chatRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public ChatMessage sendMessage(
            String matchId,
            ChatMessageRequest request
    ) {

        String userId = request.getUserId().trim();
        String username = request.getUsername().trim();
        String message = request.getMessage().trim();

        if (username.isEmpty() || message.isEmpty()) {
            throw new IllegalArgumentException(
                    "Username and message cannot be empty."
            );
        }

        if (username.length() > 30 || message.length() > 300) {
            throw new IllegalArgumentException(
                    "Username or message exceeds the allowed length."
            );
        }

        ChatMessage chatMessage = new ChatMessage(
                matchId,
                userId,
                username,
                message
        );

        // Save message in MongoDB first
        ChatMessage savedMessage = chatRepository.save(chatMessage);

        // Broadcast saved message to all fans watching this match
        messagingTemplate.convertAndSend(
                "/topic/matches/" + matchId + "/chat",
                savedMessage
        );

        return savedMessage;
    }

    public List<ChatMessage> getMessages(String matchId) {

        List<ChatMessage> messages =
                chatRepository.findTop100ByMatchIdOrderByCreatedAtDesc(
                        matchId
                );

        // Return oldest to newest
        return messages.reversed();
    }
}
