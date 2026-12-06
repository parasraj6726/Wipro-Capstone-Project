package com.connectx.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public class AddParticipantsRequest {

    @NotEmpty(message = "At least one user ID is required")
    private List<Long> userIds;

    public List<Long> getUserIds() {
        return userIds;
    }

    public void setUserIds(List<Long> userIds) {
        this.userIds = userIds;
    }
}
