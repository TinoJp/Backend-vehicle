package com.vehiclecare.dto;

import jakarta.validation.constraints.NotBlank;

public record RepairCreateRequest(
        @NotBlank(message = "Appointment id is required.")
        String appointmentId
) {
}
