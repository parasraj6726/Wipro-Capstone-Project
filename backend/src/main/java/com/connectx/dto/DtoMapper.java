package com.connectx.dto;

import com.connectx.dto.response.*;
import com.connectx.entity.*;
import com.connectx.enums.ReceiptStatus;

import java.util.Collections;
import java.util.List;

public final class DtoMapper {

    private DtoMapper() {}

    public static UserResponse toUserResponse(User user) {
        if (user == null) {
            return null;
        }
        return new UserResponse(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getProfilePicture(),
            user.getBio(),
            user.getStatus(),
            user.getLastSeen(),
            user.getCreatedAt()
        );
    }

    public static ParticipantResponse toParticipantResponse(ChatParticipant cp) {
        User user = cp.getUser();
        return new ParticipantResponse(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getProfilePicture(),
            user.getStatus(),
            user.getLastSeen(),
            cp.getRole(),
            cp.getJoinedAt()
        );
    }

    public static ReceiptResponse toReceiptResponse(MessageReceipt receipt) {
        return new ReceiptResponse(
            receipt.getUser().getId(),
            receipt.getUser().getUsername(),
            receipt.getStatus(),
            receipt.getUpdatedAt()
        );
    }

    public static MessageResponse toMessageResponse(Message message, List<MessageReceipt> receipts) {
        MessageResponse dto = new MessageResponse();
        dto.setId(message.getId());
        dto.setChatId(message.getChat().getId());
        dto.setSenderId(message.getSender().getId());
        dto.setSenderUsername(message.getSender().getUsername());
        dto.setSenderProfilePicture(message.getSender().getProfilePicture());
        dto.setMessageType(message.getMessageType());
        dto.setCreatedAt(message.getCreatedAt());
        dto.setUpdatedAt(message.getUpdatedAt());
        dto.setDeleted(message.isDeleted());

        if (message.isDeleted()) {
            dto.setContent("This message was deleted");
            dto.setAttachmentUrl(null);
            dto.setAttachmentName(null);
            dto.setAttachmentSize(null);
        } else {
            dto.setContent(message.getContent());
            dto.setAttachmentUrl(message.getAttachmentUrl());
            dto.setAttachmentName(message.getAttachmentName());
            dto.setAttachmentSize(message.getAttachmentSize());
        }

        List<ReceiptResponse> receiptDtos = receipts == null
            ? Collections.emptyList()
            : receipts.stream().map(DtoMapper::toReceiptResponse).toList();
        dto.setReceipts(receiptDtos);
        dto.setOverallStatus(computeOverallStatus(receiptDtos));
        return dto;
    }

    public static ChatResponse toChatResponse(
        Chat chat,
        List<ChatParticipant> participants,
        MessageResponse lastMessage,
        long unreadCount
    ) {
        ChatResponse dto = new ChatResponse();
        dto.setId(chat.getId());
        dto.setChatName(chat.getChatName());
        dto.setChatType(chat.getChatType());
        dto.setCreatedAt(chat.getCreatedAt());
        dto.setParticipants(participants.stream().map(DtoMapper::toParticipantResponse).toList());
        dto.setLastMessage(lastMessage);
        dto.setUnreadCount(unreadCount);
        return dto;
    }

    private static ReceiptStatus computeOverallStatus(List<ReceiptResponse> receipts) {
        if (receipts == null || receipts.isEmpty()) {
            return ReceiptStatus.SENT;
        }
        boolean allRead = receipts.stream().allMatch(r -> r.getStatus() == ReceiptStatus.READ);
        if (allRead) {
            return ReceiptStatus.READ;
        }
        boolean anyDeliveredOrRead = receipts.stream()
            .anyMatch(r -> r.getStatus() == ReceiptStatus.DELIVERED || r.getStatus() == ReceiptStatus.READ);
        return anyDeliveredOrRead ? ReceiptStatus.DELIVERED : ReceiptStatus.SENT;
    }
}
