package com.vehiclecare.mapper;

import com.vehiclecare.dto.ServiceResponse;
import com.vehiclecare.entity.Service;

public final class ServiceMapper {

    private ServiceMapper() {
    }

    public static ServiceResponse toResponse(Service service) {
        return new ServiceResponse(
                service.getId() == null ? null : service.getId().toString(),
                service.getName(),
                service.getDescription(),
                service.getPrice(),
                service.getDurationMinutes(),
                service.getIcon(),
                service.getActive()
        );
    }
}
