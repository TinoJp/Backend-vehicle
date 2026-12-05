package com.vehiclecare.mapper;

import com.vehiclecare.dto.UserResponse;
import com.vehiclecare.entity.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId() == null ? null : user.getId().toString(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole() == null ? null : user.getRole().name(),
                user.getCreatedAt() == null ? null : user.getCreatedAt().toString(),
                user.getAvatarColor(),
                user.getAddress() == null ? "" : user.getAddress()
        );
    }
}
