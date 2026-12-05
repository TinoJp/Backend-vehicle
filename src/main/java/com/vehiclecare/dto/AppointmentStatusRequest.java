package com.vehiclecare.dto;

import com.vehiclecare.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AppointmentStatusRequest(
        @NotNull(message = "Status is required.")
        AppointmentStatus status,

        @Size(max = 500, message = "Status note is too long.")
        String note
) {
}
