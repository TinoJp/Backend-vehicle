package com.vehiclecare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ActivityRequest(
        @NotBlank(message = "Activity message is required.")
        @Size(max = 500, message = "Activity message is too long.")
        String message,

        @Pattern(regexp = "info|success|warning", message = "Activity type must be info, success or warning.")
        String type
) {
}
