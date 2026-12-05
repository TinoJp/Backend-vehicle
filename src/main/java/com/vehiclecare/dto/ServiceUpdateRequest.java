package com.vehiclecare.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ServiceUpdateRequest(
        @Size(max = 120, message = "Service name is too long.")
        String name,

        @Size(max = 1000, message = "Description is too long.")
        String description,

        @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than zero.")
        BigDecimal price,

        @Min(value = 1, message = "Duration must be at least one minute.")
        Integer durationMinutes,

        @Size(max = 80, message = "Icon is too long.")
        String icon,

        Boolean active
) {
}
