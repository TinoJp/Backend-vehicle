package com.vehiclecare.mapper;

import com.vehiclecare.dto.AppointmentResponse;
import com.vehiclecare.entity.Appointment;

import java.time.format.DateTimeFormatter;

public final class AppointmentMapper {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private AppointmentMapper() {
    }

    public static AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId() == null ? null : appointment.getId().toString(),
                appointment.getReference(),
                appointment.getCustomer() == null || appointment.getCustomer().getId() == null
                        ? null : appointment.getCustomer().getId().toString(),
                appointment.getVehicle() == null || appointment.getVehicle().getId() == null
                        ? null : appointment.getVehicle().getId().toString(),
                appointment.getService() == null || appointment.getService().getId() == null
                        ? null : appointment.getService().getId().toString(),
                appointment.getDate() == null ? null : appointment.getDate().toString(),
                appointment.getTime() == null ? null : appointment.getTime().format(TIME_FORMAT),
                appointment.getProblem(),
                appointment.getStatus() == null ? null : appointment.getStatus().name(),
                appointment.getCreatedAt() == null ? null : appointment.getCreatedAt().toString(),
                appointment.getStatusNote()
        );
    }
}
