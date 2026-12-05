package com.vehiclecare.service;

import com.vehiclecare.dto.AppointmentCreateRequest;
import com.vehiclecare.dto.AppointmentResponse;
import com.vehiclecare.dto.AppointmentStatusRequest;
import com.vehiclecare.entity.Appointment;
import com.vehiclecare.entity.AppointmentStatus;
import com.vehiclecare.entity.Role;
import com.vehiclecare.entity.Service;
import com.vehiclecare.entity.User;
import com.vehiclecare.entity.Vehicle;
import com.vehiclecare.exception.BadRequestException;
import com.vehiclecare.exception.ForbiddenException;
import com.vehiclecare.exception.NotFoundException;
import com.vehiclecare.mapper.AppointmentMapper;
import com.vehiclecare.repository.AppointmentRepository;
import com.vehiclecare.repository.ServiceRepository;
import com.vehiclecare.repository.UserRepository;
import com.vehiclecare.repository.VehicleRepository;
import com.vehiclecare.security.AuthenticatedUser;
import com.vehiclecare.security.SecurityUtils;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@org.springframework.stereotype.Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceRepository serviceRepository;
    private final UserRepository userRepository;
    private final RepairService repairService;
    private final ActivityService activityService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              VehicleRepository vehicleRepository,
                              ServiceRepository serviceRepository,
                              UserRepository userRepository,
                              RepairService repairService,
                              ActivityService activityService) {
        this.appointmentRepository = appointmentRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceRepository = serviceRepository;
        this.userRepository = userRepository;
        this.repairService = repairService;
        this.activityService = activityService;
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> list(UUID customerId) {
        AuthenticatedUser current = SecurityUtils.currentUser();
        List<Appointment> appointments;

        if (current.getRole() == Role.ADMIN) {
            appointments = customerId == null
                    ? appointmentRepository.findAllByOrderByCreatedAtDesc()
                    : appointmentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        } else {
            if (customerId != null && !customerId.equals(current.getId())) {
                throw new ForbiddenException("You cannot access another customer's appointments.");
            }
            appointments = appointmentRepository.findByCustomerIdOrderByCreatedAtDesc(current.getId());
        }

        return appointments.stream().map(AppointmentMapper::toResponse).toList();
    }

    @Transactional
    public AppointmentResponse create(AppointmentCreateRequest request) {
        AuthenticatedUser current = SecurityUtils.currentUser();
        User customer = resolveCustomer(request.customerId(), current);

        Vehicle vehicle = vehicleRepository.findById(ParsingUtils.parseUuid(request.vehicleId(), "Vehicle id"))
                .orElseThrow(() -> new NotFoundException("Vehicle not found."));
        if (!vehicle.getCustomer().getId().equals(customer.getId())) {
            throw new ForbiddenException("You can only book services for vehicles you own.");
        }

        Service service = serviceRepository.findById(ParsingUtils.parseUuid(request.serviceId(), "Service id"))
                .orElseThrow(() -> new NotFoundException("Service not found."));
        if (!Boolean.TRUE.equals(service.getActive())) {
            throw new BadRequestException("This service is not currently available.");
        }

        LocalDate date = ParsingUtils.parseDate(request.date(), "Appointment date");
        if (date.isBefore(LocalDate.now())) {
            throw new BadRequestException("Appointment date cannot be in the past.");
        }

        Appointment appointment = new Appointment();
        appointment.setReference(generateReference());
        appointment.setCustomer(customer);
        appointment.setVehicle(vehicle);
        appointment.setService(service);
        appointment.setDate(date);
        appointment.setTime(ParsingUtils.parseTime(request.time()));
        appointment.setProblem(request.problem().trim());
        appointment.setStatus(AppointmentStatus.PENDING);
        appointment.setCreatedAt(Instant.now());

        Appointment saved = appointmentRepository.save(appointment);
        activityService.log(customer,
                "Appointment " + saved.getReference() + " for " + service.getName()
                        + " was submitted and is pending review.", "info");
        return AppointmentMapper.toResponse(saved);
    }

    @Transactional
    public AppointmentResponse updateStatus(UUID id, AppointmentStatusRequest request) {
        SecurityUtils.requireAdmin();

        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Appointment not found."));

        AppointmentStatus target = request.status();
        if (target == AppointmentStatus.PENDING) {
            throw new BadRequestException("An appointment cannot be moved back to pending.");
        }
        if (target == AppointmentStatus.COMPLETED) {
            throw new BadRequestException("Complete the repair work to mark this appointment as completed.");
        }
        if (appointment.getStatus() != AppointmentStatus.PENDING) {
            throw new BadRequestException("Only pending appointments can be approved or rejected.");
        }

        if (target == AppointmentStatus.APPROVED) {
            appointment.setStatus(AppointmentStatus.APPROVED);
            appointment.setStatusNote(request.note() == null || request.note().isBlank()
                    ? "Approved. Repair intake created." : request.note().trim());
            Appointment saved = appointmentRepository.save(appointment);
            repairService.ensureRepair(saved);
            activityService.log(appointment.getCustomer(),
                    "Appointment " + saved.getReference() + " was approved. Repair tracking is now available.",
                    "success");
            return AppointmentMapper.toResponse(saved);
        }

        if (target == AppointmentStatus.REJECTED) {
            appointment.setStatus(AppointmentStatus.REJECTED);
            appointment.setStatusNote(request.note() == null || request.note().isBlank()
                    ? "Appointment rejected by the service center." : request.note().trim());
            Appointment saved = appointmentRepository.save(appointment);
            activityService.log(appointment.getCustomer(),
                    "Appointment " + saved.getReference() + " was rejected: " + saved.getStatusNote(),
                    "warning");
            return AppointmentMapper.toResponse(saved);
        }

        throw new BadRequestException("Unsupported appointment status.");
    }

    @Transactional(readOnly = true)
    public Appointment findAppointment(UUID id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Appointment not found."));
    }

    private User resolveCustomer(String requestedCustomerId, AuthenticatedUser current) {
        if (current.getRole() == Role.ADMIN) {
            if (requestedCustomerId == null || requestedCustomerId.isBlank()) {
                throw new BadRequestException("customerId is required when an administrator books an appointment.");
            }
            return findCustomer(ParsingUtils.parseUuid(requestedCustomerId, "Customer id"));
        }

        if (requestedCustomerId != null && !requestedCustomerId.isBlank()
                && !ParsingUtils.parseUuid(requestedCustomerId, "Customer id").equals(current.getId())) {
            throw new ForbiddenException("You can only book appointments for your own account.");
        }
        return findCustomer(current.getId());
    }

    private User findCustomer(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Customer account not found."));
        if (user.getRole() != Role.CUSTOMER) {
            throw new BadRequestException("Appointments can only be booked for customer accounts.");
        }
        return user;
    }

    private String generateReference() {
        int year = LocalDate.now().getYear();
        for (int attempt = 0; attempt < 50; attempt++) {
            int sequence = ThreadLocalRandom.current().nextInt(1000, 10000);
            String reference = "VC-" + year + "-" + sequence;
            if (!appointmentRepository.existsByReference(reference)) {
                return reference;
            }
        }
        return "VC-" + year + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
