package com.connectx.controller;

import com.connectx.dto.request.AddParticipantsRequest;
import com.connectx.dto.request.CreateChatRequest;
import com.connectx.dto.response.ChatResponse;
import com.connectx.security.UserPrincipal;
import com.connectx.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chats")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ResponseEntity<ChatResponse> createChat(
        @Valid @RequestBody CreateChatRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chatService.createChat(principal.getId(), request));
    }

    @GetMapping
    public ResponseEntity<List<ChatResponse>> getUserChats(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(chatService.getUserChats(principal.getId()));
    }

    @GetMapping("/{chatId}")
    public ResponseEntity<ChatResponse> getChatById(
        @PathVariable Long chatId,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(chatService.getChatById(chatId, principal.getId()));
    }

    @PostMapping("/{chatId}/participants")
    public ResponseEntity<ChatResponse> addParticipants(
        @PathVariable Long chatId,
        @Valid @RequestBody AddParticipantsRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(chatService.addParticipants(chatId, principal.getId(), request));
    }
}
