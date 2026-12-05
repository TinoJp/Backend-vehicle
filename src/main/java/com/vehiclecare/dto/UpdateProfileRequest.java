package com.vehiclecare.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(min = 1, max = 120, message = "Full name must be between 1 and 120 characters.")
        String fullName,

        @Pattern(regexp = "^$|^[+\\d][\\d\\s\\-()]{6,19}$", message = "Enter a valid phone number.")
        String phone,

        @Size(max = 255, message = "Address is too long.")
        String address
) {
}
