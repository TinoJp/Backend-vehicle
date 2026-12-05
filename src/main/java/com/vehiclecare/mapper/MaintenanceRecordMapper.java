package com.vehiclecare.mapper;

import com.vehiclecare.dto.MaintenanceRecordResponse;
import com.vehiclecare.entity.MaintenanceRecord;

public final class MaintenanceRecordMapper {

    private MaintenanceRecordMapper() {
    }

    public static MaintenanceRecordResponse toResponse(MaintenanceRecord record) {
        return new MaintenanceRecordResponse(
                record.getId() == null ? null : record.getId().toString(),
                record.getVehicle() == null || record.getVehicle().getId() == null
                        ? null : record.getVehicle().getId().toString(),
                record.getCustomer() == null || record.getCustomer().getId() == null
                        ? null : record.getCustomer().getId().toString(),
                record.getService() == null || record.getService().getId() == null
                        ? null : record.getService().getId().toString(),
                record.getDate() == null ? null : record.getDate().toString(),
                record.getMileage(),
                record.getCost(),
                record.getMechanic(),
                record.getDescription(),
                record.getAppointmentRef()
        );
    }
}
