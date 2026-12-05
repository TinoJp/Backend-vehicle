package com.vehiclecare.dto;

public record AppointmentResponse(
        String id,
        String reference,
        String customerId,
        String vehicleId,
        String serviceId,
        String date,
        String time,
        String problem,
        String status,
        String createdAt,
        String statusNote
) {
}
