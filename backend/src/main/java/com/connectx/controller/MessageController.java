package com.connectx.controller;

import com.connectx.dto.request.SendMessageRequest;
import com.connectx.dto.request.UpdateMessageRequest;
import com.connectx.dto.response.MessageResponse;
import com.connectx.dto.response.PageResponse;
import com.connectx.dto.websocket.ReadReceiptEvent;
import com.connectx.entity.ChatParticipant;
import com.connectx.enums.ReceiptStatus;
import com.connectx.repository.ChatParticipantRepository;
import com.connectx.security.UserPrincipal;
import com.connectx.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MessageController {

    private final MessageService messageService;
    private final ChatParticipantRepository chatParticipantRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public MessageController(
        MessageService messageService,
        ChatParticipantRepository chatParticipantRepository,
        SimpMessagingTemplate messagingTemplate
    ) {
        this.messageService = messageService;
        this.chatParticipantRepository = chatParticipantRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping("/chats/{chatId}/messages")
    public ResponseEntity<PageResponse<MessageResponse>> getChatMessages(
        @PathVariable Long chatId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "30") int size,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(messageService.getChatMessages(chatId, principal.getId(), page, size));
    }

    @PostMapping("/chats/{chatId}/messages")
    public ResponseEntity<MessageResponse> sendMessage(
        @PathVariable Long chatId,
        @Valid @RequestBody SendMessageRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        MessageResponse saved = messageService.sendMessage(chatId, principal.getId(), request);
        messagingTemplate.convertAndSend("/topic/chat/" + chatId, saved);
        List<ChatParticipant> participants = chatParticipantRepository.findByChatIdWithUser(chatId);
        for (ChatParticipant cp : participants) {
            messagingTemplate.convertAndSendToUser(cp.getUser().getEmail(), "/queue/messages", saved);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/chats/{chatId}/read")
    public ResponseEntity<Map<String, Object>> markChatAsRead(
        @PathVariable Long chatId,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        List<Long> messageIds = messageService.markChatAsRead(chatId, principal.getId());
        if (!messageIds.isEmpty()) {
            ReadReceiptEvent event = new ReadReceiptEvent(
                chatId,
                principal.getId(),
                principal.getDisplayUsername(),
                messageIds,
                ReceiptStatus.READ,
                Instant.now()
            );
            messagingTemplate.convertAndSend("/topic/chat/" + chatId + "/receipts", event);
        }
        return ResponseEntity.ok(Map.of("chatId", chatId, "readMessageIds", messageIds));
    }

    @PutMapping("/messages/{messageId}")
    public ResponseEntity<MessageResponse> editMessage(
        @PathVariable Long messageId,
        @Valid @RequestBody UpdateMessageRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        MessageResponse updated = messageService.editMessage(messageId, principal.getId(), request);
        messagingTemplate.convertAndSend("/topic/chat/" + updated.getChatId(), updated);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/messages/{messageId}")
    public ResponseEntity<MessageResponse> deleteMessage(
        @PathVariable Long messageId,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        MessageResponse deleted = messageService.deleteMessage(messageId, principal.getId());
        messagingTemplate.convertAndSend("/topic/chat/" + deleted.getChatId(), deleted);
        return ResponseEntity.ok(deleted);
    }
}
