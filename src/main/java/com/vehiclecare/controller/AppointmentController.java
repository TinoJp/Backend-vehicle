package com.vehiclecare.controller;

import com.vehiclecare.dto.AppointmentCreateRequest;
import com.vehiclecare.dto.AppointmentResponse;
import com.vehiclecare.dto.AppointmentStatusRequest;
import com.vehiclecare.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/appointments")
@Tag(name = "Appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping
    @Operation(summary = "List appointments, optionally filtered by customer")
    public List<AppointmentResponse> list(@RequestParam(required = false) UUID customerId) {
        return appointmentService.list(customerId);
    }

    @PostMapping
    @Operation(summary = "Book a maintenance appointment")
    public ResponseEntity<AppointmentResponse> create(
            @Valid @RequestBody AppointmentCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.create(request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Approve or reject an appointment (administrator only)")
    public AppointmentResponse updateStatus(@PathVariable UUID id,
                                            @Valid @RequestBody AppointmentStatusRequest request) {
        return appointmentService.updateStatus(id, request);
    }
}
