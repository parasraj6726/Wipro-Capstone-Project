package com.connectx.dto.response;

import com.connectx.enums.MessageType;

public class FileUploadResponse {

    private String url;
    private String fileName;
    private long fileSize;
    private String mimeType;
    private MessageType messageType;

    public FileUploadResponse() {}

    public FileUploadResponse(String url, String fileName, long fileSize, String mimeType, MessageType messageType) {
        this.url = url;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.mimeType = mimeType;
        this.messageType = messageType;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public MessageType getMessageType() {
        return messageType;
    }

    public void setMessageType(MessageType messageType) {
        this.messageType = messageType;
    }
}
