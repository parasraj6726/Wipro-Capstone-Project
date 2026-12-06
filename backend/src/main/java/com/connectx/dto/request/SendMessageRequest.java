package com.connectx.dto.request;

import com.connectx.enums.MessageType;
import jakarta.validation.constraints.Size;

public class SendMessageRequest {

    @Size(max = 5000, message = "Message content must not exceed 5000 characters")
    private String content;

    private MessageType messageType = MessageType.TEXT;

    @Size(max = 512, message = "Attachment URL must not exceed 512 characters")
    private String attachmentUrl;

    @Size(max = 255, message = "Attachment name must not exceed 255 characters")
    private String attachmentName;

    private Long attachmentSize;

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
}
