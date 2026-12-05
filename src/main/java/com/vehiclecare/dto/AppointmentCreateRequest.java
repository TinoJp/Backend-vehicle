package com.vehiclecare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AppointmentCreateRequest(
        String customerId,

        @NotBlank(message = "Vehicle is required.")
        String vehicleId,

        @NotBlank(message = "Service is required.")
        String serviceId,

        @NotBlank(message = "Appointment date is required.")
        @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Appointment date must use YYYY-MM-DD format.")
        String date,

        @NotBlank(message = "Appointment time is required.")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Appointment time must use HH:mm format.")
        String time,

        @NotBlank(message = "Please describe the problem.")
        @Size(min = 5, max = 2000, message = "Problem description must be between 5 and 2000 characters.")
        String problem
) {
}
