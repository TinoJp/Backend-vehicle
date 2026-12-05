package com.vehiclecare.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VehicleRequest(
        String customerId,

        @NotBlank(message = "Registration number is required.")
        @Size(min = 2, max = 30, message = "Registration number must be between 2 and 30 characters.")
        String registrationNumber,

        @NotBlank(message = "Make is required.")
        @Size(max = 80, message = "Make is too long.")
        String make,

        @NotBlank(message = "Model is required.")
        @Size(max = 80, message = "Model is too long.")
        String model,

        @Min(value = 1900, message = "Year must be 1900 or later.")
        @Max(value = 2100, message = "Year is not valid.")
        Integer year,

        @Size(max = 40, message = "Color is too long.")
        String color,

        @Size(max = 40, message = "Fuel type is too long.")
        String fuelType,

        @Min(value = 0, message = "Mileage cannot be negative.")
        Integer mileage,

        @Size(max = 5_000_000, message = "Vehicle image is too large.")
        String imageUrl,

        @Size(max = 500, message = "Retrieval location is too long.")
        String retrievalLocation
) {
}
