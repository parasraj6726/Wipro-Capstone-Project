package com.connectx.websocket;

import com.connectx.dto.request.SendMessageRequest;
import com.connectx.dto.response.MessageResponse;
import com.connectx.dto.websocket.ReadReceiptEvent;
import com.connectx.dto.websocket.ReadReceiptRequest;
import com.connectx.dto.websocket.TypingEvent;
import com.connectx.dto.websocket.WsChatMessageRequest;
import com.connectx.entity.ChatParticipant;
import com.connectx.enums.ReceiptStatus;
import com.connectx.exception.BadRequestException;
import com.connectx.repository.ChatParticipantRepository;
import com.connectx.security.UserPrincipal;
import com.connectx.service.ChatService;
import com.connectx.service.MessageService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.Instant;
import java.util.List;

@Controller
public class StompChatController {

    private final MessageService messageService;
    private final ChatService chatService;
    private final ChatParticipantRepository chatParticipantRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public StompChatController(
        MessageService messageService,
        ChatService chatService,
        ChatParticipantRepository chatParticipantRepository,
        SimpMessagingTemplate messagingTemplate
    ) {
        this.messageService = messageService;
        this.chatService = chatService;
        this.chatParticipantRepository = chatParticipantRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/chat.send")
    public void sendMessage(@Payload WsChatMessageRequest payload, Principal principal) {
        UserPrincipal user = extractPrincipal(principal);
        if (payload.getChatId() == null) {
            throw new BadRequestException("chatId is required");
        }

        SendMessageRequest request = new SendMessageRequest();
        request.setContent(payload.getContent());
        request.setMessageType(payload.getMessageType());
        request.setAttachmentUrl(payload.getAttachmentUrl());
        request.setAttachmentName(payload.getAttachmentName());
        request.setAttachmentSize(payload.getAttachmentSize());

        MessageResponse saved = messageService.sendMessage(payload.getChatId(), user.getId(), request);
        messagingTemplate.convertAndSend("/topic/chat/" + payload.getChatId(), saved);

        List<ChatParticipant> participants = chatParticipantRepository.findByChatIdWithUser(payload.getChatId());
        for (ChatParticipant cp : participants) {
            messagingTemplate.convertAndSendToUser(
                cp.getUser().getEmail(),
                "/queue/messages",
                saved
            );
        }
    }

    @MessageMapping("/chat.typing")
    public void typingIndicator(@Payload TypingEvent payload, Principal principal) {
        UserPrincipal user = extractPrincipal(principal);
        if (payload.getChatId() == null) {
            return;
        }
        chatService.assertParticipant(payload.getChatId(), user.getId());

        TypingEvent event = new TypingEvent(
            payload.getChatId(),
            user.getId(),
            user.getDisplayUsername(),
            payload.isTyping()
        );
        messagingTemplate.convertAndSend("/topic/chat/" + payload.getChatId() + "/typing", event);
    }

    @MessageMapping("/chat.read")
    public void markAsRead(@Payload ReadReceiptRequest payload, Principal principal) {
        UserPrincipal user = extractPrincipal(principal);
        if (payload.getChatId() == null) {
            return;
        }
        List<Long> readIds = messageService.markChatAsRead(payload.getChatId(), user.getId());
        if (!readIds.isEmpty()) {
            ReadReceiptEvent event = new ReadReceiptEvent(
                payload.getChatId(),
                user.getId(),
                user.getDisplayUsername(),
                readIds,
                ReceiptStatus.READ,
                Instant.now()
            );
            messagingTemplate.convertAndSend("/topic/chat/" + payload.getChatId() + "/receipts", event);
        }
    }

    private UserPrincipal extractPrincipal(Principal principal) {
        if (principal instanceof UsernamePasswordAuthenticationToken auth
            && auth.getPrincipal() instanceof UserPrincipal userPrincipal) {
            return userPrincipal;
        }
        throw new AccessDeniedException("Unauthenticated WebSocket principal");
    }
}
