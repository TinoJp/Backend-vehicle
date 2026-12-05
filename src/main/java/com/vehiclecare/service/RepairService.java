package com.vehiclecare.service;

import com.vehiclecare.dto.RepairCreateRequest;
import com.vehiclecare.dto.RepairResponse;
import com.vehiclecare.dto.RepairUpdateRequest;
import com.vehiclecare.entity.Appointment;
import com.vehiclecare.entity.AppointmentStatus;
import com.vehiclecare.entity.MaintenanceRecord;
import com.vehiclecare.entity.Repair;
import com.vehiclecare.entity.RepairStage;
import com.vehiclecare.entity.Role;
import com.vehiclecare.exception.BadRequestException;
import com.vehiclecare.exception.ForbiddenException;
import com.vehiclecare.exception.NotFoundException;
import com.vehiclecare.mapper.RepairMapper;
import com.vehiclecare.repository.AppointmentRepository;
import com.vehiclecare.repository.MaintenanceRecordRepository;
import com.vehiclecare.repository.RepairRepository;
import com.vehiclecare.security.AuthenticatedUser;
import com.vehiclecare.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class RepairService {

    private final RepairRepository repairRepository;
    private final AppointmentRepository appointmentRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final ActivityService activityService;

    public RepairService(RepairRepository repairRepository,
                         AppointmentRepository appointmentRepository,
                         MaintenanceRecordRepository maintenanceRecordRepository,
                         ActivityService activityService) {
        this.repairRepository = repairRepository;
        this.appointmentRepository = appointmentRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.activityService = activityService;
    }

    @Transactional(readOnly = true)
    public List<RepairResponse> list(List<UUID> appointmentIds) {
        AuthenticatedUser current = SecurityUtils.currentUser();

        if (current.getRole() == Role.ADMIN) {
            List<Repair> repairs = appointmentIds == null || appointmentIds.isEmpty()
                    ? repairRepository.findAllByOrderByUpdatedAtDesc()
                    : repairRepository.findAllByAppointmentIdInOrderByUpdatedAtDesc(appointmentIds);
            return repairs.stream().map(RepairMapper::toResponse).toList();
        }

        Set<UUID> ownedAppointmentIds = new HashSet<>(
                appointmentRepository.findByCustomerIdOrderByCreatedAtDesc(current.getId())
                        .stream().map(Appointment::getId).toList());

        if (appointmentIds != null && !appointmentIds.isEmpty()) {
            for (UUID appointmentId : appointmentIds) {
                if (!ownedAppointmentIds.contains(appointmentId)) {
                    throw new ForbiddenException("You cannot access another customer's repair records.");
                }
            }
            List<Repair> repairs = repairRepository
                    .findAllByAppointmentIdInOrderByUpdatedAtDesc(appointmentIds);
            return repairs.stream().map(RepairMapper::toResponse).toList();
        }

        return repairRepository.findAllByAppointmentCustomerIdOrderByUpdatedAtDesc(current.getId())
                .stream().map(RepairMapper::toResponse).toList();
    }

    @Transactional
    public RepairResponse create(RepairCreateRequest request) {
        SecurityUtils.requireAdmin();
        UUID appointmentId = ParsingUtils.parseUuid(request.appointmentId(), "Appointment id");
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new NotFoundException("Appointment not found."));
        return RepairMapper.toResponse(ensureRepair(appointment));
    }

    @Transactional
    public Repair ensureRepair(Appointment appointment) {
        return repairRepository.findByAppointmentId(appointment.getId())
                .orElseGet(() -> {
                    Repair repair = new Repair();
                    repair.setAppointment(appointment);
                    repair.setStage(RepairStage.APPOINTMENT_CONFIRMED);
                    repair.setMechanic("Unassigned");
                    repair.setNotes("Repair intake created. A mechanic will be assigned shortly.");
                    repair.setEstimatedCompletion(LocalDate.now().plusDays(3));
                    repair.setUpdatedAt(Instant.now());
                    return repairRepository.save(repair);
                });
    }

    @Transactional
    public RepairResponse update(UUID id, RepairUpdateRequest request) {
        SecurityUtils.requireAdmin();
        Repair repair = repairRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Repair record not found."));
        Appointment appointment = repair.getAppointment();

        if (request.mechanic() != null) {
            repair.setMechanic(ParsingUtils.requireNonBlank(request.mechanic(), "Mechanic"));
        }
        if (request.notes() != null) {
            repair.setNotes(ParsingUtils.requireNonBlank(request.notes(), "Workshop notes"));
        }
        if (request.estimatedCompletion() != null) {
            repair.setEstimatedCompletion(
                    ParsingUtils.parseOptionalDate(request.estimatedCompletion(), "Estimated completion"));
        }
        if (request.stage() != null) {
            repair.setStage(request.stage());
        }

        Repair saved = repairRepository.save(repair);

        if (saved.getStage() == RepairStage.COMPLETED) {
            completeRepair(appointment, saved);
        } else {
            activityService.log(appointment.getCustomer(),
                    "Repair for appointment " + appointment.getReference() + " is now "
                            + readableStage(saved.getStage()) + ".", "info");
        }

        return RepairMapper.toResponse(saved);
    }

    public Repair findRepair(UUID id) {
        return repairRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Repair record not found."));
    }

    private void completeRepair(Appointment appointment, Repair repair) {
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointmentRepository.save(appointment);

        String reference = appointment.getReference();
        if (reference != null && !maintenanceRecordRepository.existsByAppointmentRef(reference)) {
            MaintenanceRecord record = new MaintenanceRecord();
            record.setVehicle(appointment.getVehicle());
            record.setCustomer(appointment.getCustomer());
            record.setService(appointment.getService());
            record.setDate(LocalDate.now());
            // Vehicle mileage is optional, but a maintenance record requires a value.
            Integer vehicleMileage = appointment.getVehicle().getMileage();
            record.setMileage(vehicleMileage == null ? 0 : vehicleMileage);
            record.setCost(appointment.getService().getPrice());
            record.setMechanic(repair.getMechanic());
            record.setDescription(repair.getNotes() == null || repair.getNotes().isBlank()
                    ? "Completed " + appointment.getService().getName()
                    : repair.getNotes());
            record.setAppointmentRef(reference);
            maintenanceRecordRepository.save(record);
        }

        activityService.log(appointment.getCustomer(),
                "Repair completed for appointment " + reference
                        + ". A maintenance record has been added to your history.", "success");
    }

    private String readableStage(RepairStage stage) {
        if (stage == null) {
            return "updated";
        }
        return stage.name().replace('_', ' ').toLowerCase();
    }
}
