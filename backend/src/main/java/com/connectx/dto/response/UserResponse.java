package com.connectx.dto.response;

import com.connectx.enums.UserStatus;
import java.time.Instant;

public class UserResponse {

    private Long id;
    private String username;
    private String email;
    private String profilePicture;
    private String bio;
    private UserStatus status;
    private Instant lastSeen;
    private Instant createdAt;

    public UserResponse() {}

    public UserResponse(
        Long id,
        String username,
        String email,
        String profilePicture,
        String bio,
        UserStatus status,
        Instant lastSeen,
        Instant createdAt
    ) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.profilePicture = profilePicture;
        this.bio = bio;
        this.status = status;
        this.lastSeen = lastSeen;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
