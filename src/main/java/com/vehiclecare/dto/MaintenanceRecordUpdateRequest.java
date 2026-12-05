package com.vehiclecare.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MaintenanceRecordUpdateRequest(
        String vehicleId,

        String customerId,

        String serviceId,

        String date,

        @Min(value = 0, message = "Mileage cannot be negative.")
        Integer mileage,

        @DecimalMin(value = "0.0", inclusive = false, message = "Cost must be greater than zero.")
        BigDecimal cost,

        @Size(max = 120, message = "Mechanic name is too long.")
        String mechanic,

        @Size(max = 2000, message = "Description is too long.")
        String description,

        @Size(max = 40, message = "Appointment reference is too long.")
        String appointmentRef
) {
}
