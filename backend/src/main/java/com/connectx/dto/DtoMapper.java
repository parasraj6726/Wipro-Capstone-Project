package com.connectx.dto;

import com.connectx.dto.response.UserResponse;
import com.connectx.entity.User;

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
}
