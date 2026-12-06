package com.connectx.service;

import com.connectx.dto.DtoMapper;
import com.connectx.dto.request.SendMessageRequest;
import com.connectx.dto.request.UpdateMessageRequest;
import com.connectx.dto.response.MessageResponse;
import com.connectx.dto.response.PageResponse;
import com.connectx.entity.*;
import com.connectx.enums.MessageType;
import com.connectx.enums.ReceiptStatus;
import com.connectx.enums.UserStatus;
import com.connectx.exception.BadRequestException;
import com.connectx.exception.ResourceNotFoundException;
import com.connectx.exception.UnauthorizedAccessException;
import com.connectx.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final MessageReceiptRepository messageReceiptRepository;
    private final ChatRepository chatRepository;
    private final ChatParticipantRepository chatParticipantRepository;
    private final UserRepository userRepository;
    private final ChatService chatService;

    public MessageService(
        MessageRepository messageRepository,
        MessageReceiptRepository messageReceiptRepository,
        ChatRepository chatRepository,
        ChatParticipantRepository chatParticipantRepository,
        UserRepository userRepository,
        ChatService chatService
    ) {
        this.messageRepository = messageRepository;
        this.messageReceiptRepository = messageReceiptRepository;
        this.chatRepository = chatRepository;
        this.chatParticipantRepository = chatParticipantRepository;
        this.userRepository = userRepository;
        this.chatService = chatService;
    }

    @Transactional
    public MessageResponse sendMessage(Long chatId, Long senderId, SendMessageRequest request) {
        Chat chat = chatRepository.findById(chatId)
            .orElseThrow(() -> new ResourceNotFoundException("Chat not found with id: " + chatId));

        chatService.assertParticipant(chatId, senderId);

        String trimmedContent = request.getContent() != null ? request.getContent().trim() : null;
        boolean hasContent = trimmedContent != null && !trimmedContent.isEmpty();
        boolean hasAttachment = request.getAttachmentUrl() != null && !request.getAttachmentUrl().trim().isEmpty();

        if (!hasContent && !hasAttachment) {
            throw new BadRequestException("Message content or attachment is required");
        }

        User sender = userRepository.findById(senderId)
            .orElseThrow(() -> new ResourceNotFoundException("Sender not found"));

        Message message = new Message();
        message.setChat(chat);
        message.setSender(sender);
        message.setContent(hasContent ? trimmedContent : null);
        message.setMessageType(request.getMessageType() != null ? request.getMessageType() : MessageType.TEXT);
        if (hasAttachment) {
            message.setAttachmentUrl(request.getAttachmentUrl().trim());
            message.setAttachmentName(request.getAttachmentName());
            message.setAttachmentSize(request.getAttachmentSize());
        }

        Message savedMessage = messageRepository.save(message);

        List<ChatParticipant> participants = chatParticipantRepository.findByChatIdWithUser(chatId);
        List<MessageReceipt> receipts = new ArrayList<>();
        for (ChatParticipant cp : participants) {
            User recipient = cp.getUser();
            if (!recipient.getId().equals(senderId)) {
                MessageReceipt receipt = new MessageReceipt();
                receipt.setMessage(savedMessage);
                receipt.setUser(recipient);
                receipt.setStatus(recipient.getStatus() == UserStatus.ONLINE ? ReceiptStatus.DELIVERED : ReceiptStatus.SENT);
                receipts.add(receipt);
            }
        }
        if (!receipts.isEmpty()) {
            receipts = messageReceiptRepository.saveAll(receipts);
        }

        return DtoMapper.toMessageResponse(savedMessage, receipts);
    }

    @Transactional(readOnly = true)
    public PageResponse<MessageResponse> getChatMessages(Long chatId, Long currentUserId, int page, int size) {
        if (!chatRepository.existsById(chatId)) {
            throw new ResourceNotFoundException("Chat not found with id: " + chatId);
        }
        chatService.assertParticipant(chatId, currentUserId);

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);

        Page<Message> messagePage = messageRepository.findByChatIdOrderByCreatedAtDesc(
            chatId,
            PageRequest.of(safePage, safeSize)
        );

        List<Message> messagesDesc = messagePage.getContent();
        List<Long> messageIds = messagesDesc.stream().map(Message::getId).toList();

        Map<Long, List<MessageReceipt>> receiptsByMessage = messageIds.isEmpty()
            ? Collections.emptyMap()
            : messageReceiptRepository.findByMessageIdInWithUser(messageIds)
                .stream()
                .collect(Collectors.groupingBy(r -> r.getMessage().getId()));

        List<MessageResponse> chronological = new ArrayList<>(messagesDesc.size());
        for (int i = messagesDesc.size() - 1; i >= 0; i--) {
            Message msg = messagesDesc.get(i);
            chronological.add(DtoMapper.toMessageResponse(msg, receiptsByMessage.getOrDefault(msg.getId(), List.of())));
        }

        return new PageResponse<>(
            chronological,
            messagePage.getNumber(),
            messagePage.getSize(),
            messagePage.getTotalElements(),
            messagePage.getTotalPages(),
            messagePage.hasNext()
        );
    }

    @Transactional
    public MessageResponse editMessage(Long messageId, Long currentUserId, UpdateMessageRequest request) {
        Message message = messageRepository.findByIdWithDetails(messageId)
            .orElseThrow(() -> new ResourceNotFoundException("Message not found with id: " + messageId));

        if (!message.getSender().getId().equals(currentUserId)) {
            throw new UnauthorizedAccessException("You can only edit your own messages");
        }
        if (message.isDeleted()) {
            throw new BadRequestException("Cannot edit a deleted message");
        }

        message.setContent(request.getContent().trim());
        message.setUpdatedAt(Instant.now());
        Message updated = messageRepository.save(message);

        List<MessageReceipt> receipts = messageReceiptRepository.findByMessageIdInWithUser(List.of(updated.getId()));
        return DtoMapper.toMessageResponse(updated, receipts);
    }

    @Transactional
    public MessageResponse deleteMessage(Long messageId, Long currentUserId) {
        Message message = messageRepository.findByIdWithDetails(messageId)
            .orElseThrow(() -> new ResourceNotFoundException("Message not found with id: " + messageId));

        if (!message.getSender().getId().equals(currentUserId)) {
            throw new UnauthorizedAccessException("You can only delete your own messages");
        }

        message.setDeleted(true);
        message.setContent(null);
        message.setAttachmentUrl(null);
        message.setAttachmentName(null);
        message.setAttachmentSize(null);
        message.setUpdatedAt(Instant.now());
        Message saved = messageRepository.save(message);

        List<MessageReceipt> receipts = messageReceiptRepository.findByMessageIdInWithUser(List.of(saved.getId()));
        return DtoMapper.toMessageResponse(saved, receipts);
    }

    @Transactional
    public List<Long> markChatAsRead(Long chatId, Long currentUserId) {
        if (!chatRepository.existsById(chatId)) {
            throw new ResourceNotFoundException("Chat not found with id: " + chatId);
        }
        chatService.assertParticipant(chatId, currentUserId);

        List<MessageReceipt> unread = messageReceiptRepository.findUnreadReceiptsByChatIdAndUserId(chatId, currentUserId);
        if (unread.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> updatedMessageIds = new ArrayList<>(unread.size());
        for (MessageReceipt receipt : unread) {
            receipt.setStatus(ReceiptStatus.READ);
            updatedMessageIds.add(receipt.getMessage().getId());
        }
        messageReceiptRepository.saveAll(unread);
        return updatedMessageIds;
    }

    @Transactional
    public void markSentMessagesDeliveredForUser(Long userId) {
        List<MessageReceipt> pending = messageReceiptRepository.findByUserIdAndStatus(userId, ReceiptStatus.SENT);
        if (pending.isEmpty()) {
            return;
        }
        for (MessageReceipt receipt : pending) {
            receipt.setStatus(ReceiptStatus.DELIVERED);
        }
        messageReceiptRepository.saveAll(pending);
    }
}
