package com.connectx.dto.websocket;

import com.connectx.enums.UserStatus;
import java.time.Instant;

public class PresenceEvent {

    private Long userId;
    private String username;
    private UserStatus status;
    private Instant lastSeen;

    public PresenceEvent() {}

    public PresenceEvent(Long userId, String username, UserStatus status, Instant lastSeen) {
        this.userId = userId;
        this.username = username;
        this.status = status;
        this.lastSeen = lastSeen;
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

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public Instant getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(Instant lastSeen) {
        this.lastSeen = lastSeen;
    }
}
