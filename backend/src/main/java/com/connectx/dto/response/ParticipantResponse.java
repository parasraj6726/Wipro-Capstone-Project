package com.connectx.dto.response;

import com.connectx.enums.ParticipantRole;
import com.connectx.enums.UserStatus;
import java.time.Instant;

public class ParticipantResponse {

    private Long userId;
    private String username;
    private String email;
    private String profilePicture;
    private UserStatus status;
    private Instant lastSeen;
    private ParticipantRole role;
    private Instant joinedAt;

    public ParticipantResponse() {}

    public ParticipantResponse(
        Long userId,
        String username,
        String email,
        String profilePicture,
        UserStatus status,
        Instant lastSeen,
        ParticipantRole role,
        Instant joinedAt
    ) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.profilePicture = profilePicture;
        this.status = status;
        this.lastSeen = lastSeen;
        this.role = role;
        this.joinedAt = joinedAt;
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getProfilePicture() {
        return profilePicture;
    }

    public void setProfilePicture(String profilePicture) {
        this.profilePicture = profilePicture;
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

    public ParticipantRole getRole() {
        return role;
    }

    public void setRole(ParticipantRole role) {
        this.role = role;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(Instant joinedAt) {
        this.joinedAt = joinedAt;
    }
}
