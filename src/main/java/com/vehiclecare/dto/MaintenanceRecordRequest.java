package com.vehiclecare.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MaintenanceRecordRequest(
        @NotBlank(message = "Vehicle is required.")
        String vehicleId,

        String customerId,

        @NotBlank(message = "Service is required.")
        String serviceId,

        @NotBlank(message = "Record date is required.")
        @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Record date must use YYYY-MM-DD format.")
        String date,

        @NotNull(message = "Mileage is required.")
        @Min(value = 0, message = "Mileage cannot be negative.")
        Integer mileage,

        @NotNull(message = "Cost is required.")
        @DecimalMin(value = "0.0", inclusive = false, message = "Cost must be greater than zero.")
        BigDecimal cost,

        @NotBlank(message = "Mechanic is required.")
        @Size(max = 120, message = "Mechanic name is too long.")
        String mechanic,

        @NotBlank(message = "Description is required.")
        @Size(max = 2000, message = "Description is too long.")
        String description,

        @Size(max = 40, message = "Appointment reference is too long.")
        String appointmentRef
) {
}
