package com.vehiclecare.dto;

import com.vehiclecare.entity.RepairStage;
import jakarta.validation.constraints.Size;

public record RepairUpdateRequest(
        RepairStage stage,

        @Size(max = 120, message = "Mechanic name is too long.")
        String mechanic,

        @Size(max = 2000, message = "Notes are too long.")
        String notes,

        String estimatedCompletion
) {
}
