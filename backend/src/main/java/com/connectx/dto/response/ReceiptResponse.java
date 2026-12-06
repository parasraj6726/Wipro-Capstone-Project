package com.connectx.dto.response;

import com.connectx.enums.ReceiptStatus;
import java.time.Instant;

public class ReceiptResponse {

    private Long userId;
    private String username;
    private ReceiptStatus status;
    private Instant updatedAt;

    public ReceiptResponse() {}

    public ReceiptResponse(Long userId, String username, ReceiptStatus status, Instant updatedAt) {
        this.userId = userId;
        this.username = username;
        this.status = status;
        this.updatedAt = updatedAt;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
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
