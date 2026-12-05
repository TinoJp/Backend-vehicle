package com.vehiclecare.dto;

public record RepairResponse(
        String id,
        String appointmentId,
        String stage,
        String mechanic,
        String notes,
        String estimatedCompletion,
        String updatedAt
) {
}
