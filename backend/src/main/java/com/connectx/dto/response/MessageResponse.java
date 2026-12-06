package com.connectx.dto.response;

import com.connectx.enums.MessageType;
import com.connectx.enums.ReceiptStatus;
import java.time.Instant;
import java.util.List;

public class MessageResponse {

    private Long id;
    private Long chatId;
    private Long senderId;
    private String senderUsername;
    private String senderProfilePicture;
    private String content;
    private MessageType messageType;
    private String attachmentUrl;
    private String attachmentName;
    private Long attachmentSize;
    private Instant createdAt;
    private Instant updatedAt;
    private boolean deleted;
    private ReceiptStatus overallStatus;
    private List<ReceiptResponse> receipts;

    public MessageResponse() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getChatId() {
        return chatId;
    }

    public void setChatId(Long chatId) {
        this.chatId = chatId;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public String getSenderUsername() {
        return senderUsername;
    }

    public void setSenderUsername(String senderUsername) {
        this.senderUsername = senderUsername;
    }

    public String getSenderProfilePicture() {
        return senderProfilePicture;
    }

    public void setSenderProfilePicture(String senderProfilePicture) {
        this.senderProfilePicture = senderProfilePicture;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public MessageType getMessageType() {
        return messageType;
    }

    public void setMessageType(MessageType messageType) {
        this.messageType = messageType;
    }

    public String getAttachmentUrl() {
        return attachmentUrl;
    }

    public void setAttachmentUrl(String attachmentUrl) {
        this.attachmentUrl = attachmentUrl;
    }

    public String getAttachmentName() {
        return attachmentName;
    }

    public void setAttachmentName(String attachmentName) {
        this.attachmentName = attachmentName;
    }

    public Long getAttachmentSize() {
        return attachmentSize;
    }

    public void setAttachmentSize(Long attachmentSize) {
        this.attachmentSize = attachmentSize;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public ReceiptStatus getOverallStatus() {
        return overallStatus;
    }

    public void setOverallStatus(ReceiptStatus overallStatus) {
        this.overallStatus = overallStatus;
    }

    public List<ReceiptResponse> getReceipts() {
        return receipts;
    }

    public void setReceipts(List<ReceiptResponse> receipts) {
        this.receipts = receipts;
    }
}
