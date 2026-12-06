package com.connectx.dto.websocket;

import com.connectx.enums.ReceiptStatus;
import java.time.Instant;
import java.util.List;

public class ReadReceiptEvent {

    private Long chatId;
    private Long readerId;
    private String readerUsername;
    private List<Long> messageIds;
    private ReceiptStatus status;
    private Instant updatedAt;

    public ReadReceiptEvent() {}

    public ReadReceiptEvent(
        Long chatId,
        Long readerId,
        String readerUsername,
        List<Long> messageIds,
        ReceiptStatus status,
        Instant updatedAt
    ) {
        this.chatId = chatId;
        this.readerId = readerId;
        this.readerUsername = readerUsername;
        this.messageIds = messageIds;
        this.status = status;
        this.updatedAt = updatedAt;
    }

    public Long getChatId() {
        return chatId;
    }

    public void setChatId(Long chatId) {
        this.chatId = chatId;
    }

    public Long getReaderId() {
        return readerId;
    }

    public void setReaderId(Long readerId) {
        this.readerId = readerId;
    }

    public String getReaderUsername() {
        return readerUsername;
    }

    public void setReaderUsername(String readerUsername) {
        this.readerUsername = readerUsername;
    }

    public List<Long> getMessageIds() {
        return messageIds;
    }

    public void setMessageIds(List<Long> messageIds) {
        this.messageIds = messageIds;
    }

    public ReceiptStatus getStatus() {
        return status;
    }

    public void setStatus(ReceiptStatus status) {
        this.status = status;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
