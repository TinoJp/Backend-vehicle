package com.vehiclecare.service;

import com.vehiclecare.dto.MaintenanceRecordRequest;
import com.vehiclecare.dto.MaintenanceRecordResponse;
import com.vehiclecare.dto.MaintenanceRecordUpdateRequest;
import com.vehiclecare.entity.MaintenanceRecord;
import com.vehiclecare.entity.Role;
import com.vehiclecare.entity.Service;
import com.vehiclecare.entity.User;
import com.vehiclecare.entity.Vehicle;
import com.vehiclecare.exception.BadRequestException;
import com.vehiclecare.exception.ConflictException;
import com.vehiclecare.exception.NotFoundException;
import com.vehiclecare.mapper.MaintenanceRecordMapper;
import com.vehiclecare.repository.MaintenanceRecordRepository;
import com.vehiclecare.repository.ServiceRepository;
import com.vehiclecare.repository.VehicleRepository;
import com.vehiclecare.security.AuthenticatedUser;
import com.vehiclecare.security.SecurityUtils;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@org.springframework.stereotype.Service
public class MaintenanceRecordService {

    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceRepository serviceRepository;
    private final ActivityService activityService;

    public MaintenanceRecordService(MaintenanceRecordRepository maintenanceRecordRepository,
                                    VehicleRepository vehicleRepository,
                                    ServiceRepository serviceRepository,
                                    ActivityService activityService) {
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceRepository = serviceRepository;
        this.activityService = activityService;
    }

    @Transactional(readOnly = true)
    public List<MaintenanceRecordResponse> list(UUID customerId) {
        AuthenticatedUser current = SecurityUtils.currentUser();
        List<MaintenanceRecord> records;

        if (current.getRole() == Role.ADMIN) {
            records = customerId == null
                    ? maintenanceRecordRepository.findAllByOrderByDateDesc()
                    : maintenanceRecordRepository.findByCustomerIdOrderByDateDesc(customerId);
        } else {
            if (customerId != null && !customerId.equals(current.getId())) {
                throw new com.vehiclecare.exception.ForbiddenException(
                        "You cannot access another customer's maintenance records.");
            }
            records = maintenanceRecordRepository.findByCustomerIdOrderByDateDesc(current.getId());
        }

        return records.stream().map(MaintenanceRecordMapper::toResponse).toList();
    }

    @Transactional
    public MaintenanceRecordResponse create(MaintenanceRecordRequest request) {
        SecurityUtils.requireAdmin();

        Vehicle vehicle = findVehicle(request.vehicleId());
        User customer = vehicle.getCustomer();
        if (request.customerId() != null && !request.customerId().isBlank()) {
            UUID requestedCustomerId = ParsingUtils.parseUuid(request.customerId(), "Customer id");
            if (!requestedCustomerId.equals(customer.getId())) {
                throw new BadRequestException("The selected vehicle does not belong to that customer.");
            }
        }

        Service service = findService(request.serviceId());
        String appointmentRef = normalizeReference(request.appointmentRef());
        if (appointmentRef != null && maintenanceRecordRepository.existsByAppointmentRef(appointmentRef)) {
            throw new ConflictException("A maintenance record already exists for that appointment.");
        }

        MaintenanceRecord record = new MaintenanceRecord();
        record.setVehicle(vehicle);
        record.setCustomer(customer);
        record.setService(service);
        record.setDate(ParsingUtils.parseDate(request.date(), "Record date"));
        record.setMileage(request.mileage());
        record.setCost(request.cost());
        record.setMechanic(request.mechanic().trim());
        record.setDescription(request.description().trim());
        record.setAppointmentRef(appointmentRef);

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        activityService.log(customer,
                "A maintenance record was added for " + vehicle.getMake() + " " + vehicle.getModel() + ".",
                "success");
        return MaintenanceRecordMapper.toResponse(saved);
    }

    @Transactional
    public MaintenanceRecordResponse update(UUID id, MaintenanceRecordUpdateRequest request) {
        SecurityUtils.requireAdmin();
        MaintenanceRecord record = maintenanceRecordRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Maintenance record not found."));

        if (request.vehicleId() != null) {
            Vehicle vehicle = findVehicle(request.vehicleId());
            record.setVehicle(vehicle);
            record.setCustomer(vehicle.getCustomer());
        }
        if (request.customerId() != null && !request.customerId().isBlank()) {
            UUID requestedCustomerId = ParsingUtils.parseUuid(request.customerId(), "Customer id");
            if (!requestedCustomerId.equals(record.getCustomer().getId())) {
                throw new BadRequestException("The selected vehicle does not belong to that customer.");
            }
            record.setCustomer(record.getCustomer());
        }
        if (request.serviceId() != null) {
            record.setService(findService(request.serviceId()));
        }
        if (request.date() != null) {
            record.setDate(ParsingUtils.parseDate(request.date(), "Record date"));
        }
        if (request.mileage() != null) {
            record.setMileage(request.mileage());
        }
        if (request.cost() != null) {
            record.setCost(request.cost());
        }
        if (request.mechanic() != null) {
            record.setMechanic(ParsingUtils.requireNonBlank(request.mechanic(), "Mechanic"));
        }
        if (request.description() != null) {
            record.setDescription(ParsingUtils.requireNonBlank(request.description(), "Description"));
        }
        if (request.appointmentRef() != null) {
            String appointmentRef = normalizeReference(request.appointmentRef());
            if (appointmentRef != null
                    && maintenanceRecordRepository.existsByAppointmentRefAndIdNot(appointmentRef, id)) {
                throw new ConflictException("A maintenance record already exists for that appointment.");
            }
            record.setAppointmentRef(appointmentRef);
        }

        return MaintenanceRecordMapper.toResponse(maintenanceRecordRepository.save(record));
    }

    @Transactional
    public void delete(UUID id) {
        SecurityUtils.requireAdmin();
        MaintenanceRecord record = maintenanceRecordRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Maintenance record not found."));
        maintenanceRecordRepository.delete(record);
    }

    private Vehicle findVehicle(String vehicleId) {
        return vehicleRepository.findById(ParsingUtils.parseUuid(vehicleId, "Vehicle id"))
                .orElseThrow(() -> new NotFoundException("Vehicle not found."));
    }

    private Service findService(String serviceId) {
        return serviceRepository.findById(ParsingUtils.parseUuid(serviceId, "Service id"))
                .orElseThrow(() -> new NotFoundException("Service not found."));
    }

    private String normalizeReference(String reference) {
        if (reference == null || reference.isBlank()) {
            return null;
        }
        return reference.trim();
    }
}
