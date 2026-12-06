package com.connectx.controller;

import com.connectx.dto.request.SendMessageRequest;
import com.connectx.dto.request.UpdateMessageRequest;
import com.connectx.dto.response.MessageResponse;
import com.connectx.dto.response.PageResponse;
import com.connectx.security.UserPrincipal;
import com.connectx.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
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
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(messageService.sendMessage(chatId, principal.getId(), request));
    }

    @PostMapping("/chats/{chatId}/read")
    public ResponseEntity<Map<String, Object>> markChatAsRead(
        @PathVariable Long chatId,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        List<Long> messageIds = messageService.markChatAsRead(chatId, principal.getId());
        return ResponseEntity.ok(Map.of("chatId", chatId, "readMessageIds", messageIds));
    }

    @PutMapping("/messages/{messageId}")
    public ResponseEntity<MessageResponse> editMessage(
        @PathVariable Long messageId,
        @Valid @RequestBody UpdateMessageRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(messageService.editMessage(messageId, principal.getId(), request));
    }

    @DeleteMapping("/messages/{messageId}")
    public ResponseEntity<MessageResponse> deleteMessage(
        @PathVariable Long messageId,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(messageService.deleteMessage(messageId, principal.getId()));
    }
}
