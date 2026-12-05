package com.vehiclecare.dto;

import java.math.BigDecimal;

public record MaintenanceRecordResponse(
        String id,
        String vehicleId,
        String customerId,
        String serviceId,
        String date,
        Integer mileage,
        BigDecimal cost,
        String mechanic,
        String description,
        String appointmentRef
) {
}
