package com.vehiclecare.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record VehicleResponse(
        String id,
        String customerId,
        String registrationNumber,
        String make,
        String model,
        @Schema(nullable = true) Integer year,
        @Schema(nullable = true) String color,
        @Schema(nullable = true) String fuelType,
        @Schema(nullable = true) Integer mileage,
        @Schema(nullable = true) String imageUrl,
        @Schema(nullable = true) String retrievalLocation,
        String createdAt
) {
}
