package com.vehiclecare.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ServiceRequest(
        @NotBlank(message = "Service name is required.")
        @Size(max = 120, message = "Service name is too long.")
        String name,

        @NotBlank(message = "Description is required.")
        @Size(max = 1000, message = "Description is too long.")
        String description,

        @NotNull(message = "Price is required.")
        @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than zero.")
        BigDecimal price,

        @NotNull(message = "Duration is required.")
        @Min(value = 1, message = "Duration must be at least one minute.")
        Integer durationMinutes,

        @NotBlank(message = "Icon is required.")
        @Size(max = 80, message = "Icon is too long.")
        String icon,

        Boolean active
) {
}
