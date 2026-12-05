package com.vehiclecare.mapper;

import com.vehiclecare.dto.VehicleResponse;
import com.vehiclecare.entity.Vehicle;

public final class VehicleMapper {

    private VehicleMapper() {
    }

    public static VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId() == null ? null : vehicle.getId().toString(),
                vehicle.getCustomer() == null || vehicle.getCustomer().getId() == null
                        ? null : vehicle.getCustomer().getId().toString(),
                vehicle.getRegistrationNumber(),
                vehicle.getMake(),
                vehicle.getModel(),
                vehicle.getYear(),
                vehicle.getColor(),
                vehicle.getFuelType(),
                vehicle.getMileage(),
                vehicle.getImageUrl(),
                vehicle.getRetrievalLocation(),
                vehicle.getCreatedAt() == null ? null : vehicle.getCreatedAt().toString()
        );
    }
}
