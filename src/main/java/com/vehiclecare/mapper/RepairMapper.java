package com.vehiclecare.mapper;

import com.vehiclecare.dto.RepairResponse;
import com.vehiclecare.entity.Repair;

public final class RepairMapper {

    private RepairMapper() {
    }

    public static RepairResponse toResponse(Repair repair) {
        return new RepairResponse(
                repair.getId() == null ? null : repair.getId().toString(),
                repair.getAppointment() == null || repair.getAppointment().getId() == null
                        ? null : repair.getAppointment().getId().toString(),
                repair.getStage() == null ? null : repair.getStage().name(),
                repair.getMechanic(),
                repair.getNotes(),
                repair.getEstimatedCompletion() == null ? "" : repair.getEstimatedCompletion().toString(),
                repair.getUpdatedAt() == null ? null : repair.getUpdatedAt().toString()
        );
    }
}
