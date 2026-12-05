package com.vehiclecare.dto;

public record UserResponse(
        String id,
        String fullName,
        String email,
        String phone,
        String role,
        String createdAt,
        String avatarColor,
        String address
) {
}
