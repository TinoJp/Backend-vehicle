package com.vehiclecare.repository;

import com.vehiclecare.entity.Appointment;
import com.vehiclecare.entity.Repair;
import com.vehiclecare.entity.Service;
import com.vehiclecare.entity.User;
import com.vehiclecare.entity.Vehicle;
import com.vehiclecare.service.D1DatabaseService;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class RepairRepository extends D1RepositorySupport {

    public RepairRepository(D1DatabaseService database) {
        super(database);
    }

    public Optional<Repair> findById(UUID id) {
        return find("WHERE r.id = ?", id.toString()).stream().findFirst();
    }

    public Optional<Repair> findByAppointmentId(UUID appointmentId) {
        return find("WHERE r.appointment_id = ?", appointmentId.toString()).stream().findFirst();
    }

    public boolean existsByAppointmentId(UUID appointmentId) {
        return !rows("SELECT id FROM repairs WHERE appointment_id = ?", appointmentId.toString()).isEmpty();
    }

    public List<Repair> findAllByOrderByUpdatedAtDesc() {
        return find("ORDER BY r.updated_at DESC");
    }

    public List<Repair> findAllByAppointmentIdInOrderByUpdatedAtDesc(Collection<UUID> appointmentIds) {
        if (appointmentIds == null || appointmentIds.isEmpty()) return List.of();
        String placeholders = appointmentIds.stream().map(ignored -> "?").collect(Collectors.joining(", "));
        Object[] params = appointmentIds.stream().map(UUID::toString).toArray();
        return find("WHERE r.appointment_id IN (" + placeholders + ") ORDER BY r.updated_at DESC", params);
    }

    public List<Repair> findAllByAppointmentCustomerIdOrderByUpdatedAtDesc(UUID customerId) {
        return find("WHERE a.customer_id = ? ORDER BY r.updated_at DESC", customerId.toString());
    }

    public Repair save(Repair repair) {
        if (repair.getId() == null) repair.setId(UUID.randomUUID());
        if (repair.getUpdatedAt() == null) repair.setUpdatedAt(Instant.now());
        Object[] values = {repair.getAppointment().getId().toString(), repair.getStage().name(), repair.getMechanic(),
                repair.getNotes(), repair.getEstimatedCompletion() == null ? null : repair.getEstimatedCompletion().toString(),
                repair.getUpdatedAt().toString()};
        if (existsById("repairs", repair.getId())) {
            execute("UPDATE repairs SET appointment_id = ?, stage = ?, mechanic = ?, notes = ?, "
                            + "estimated_completion = ?, updated_at = ? WHERE id = ?",
                    append(values, repair.getId().toString()));
        } else {
            execute("INSERT INTO repairs (appointment_id, stage, mechanic, notes, estimated_completion, updated_at, id) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)", append(values, repair.getId().toString()));
        }
        return repair;
    }

    private List<Repair> find(String where, Object... params) {
        return rows(D1Sql.repairs(where), params).stream().map(row -> {
            User customer = D1EntityMapper.user(row, "u_");
            Vehicle vehicle = D1EntityMapper.vehicle(row, "v_");
            vehicle.setCustomer(customer);
            Service service = D1EntityMapper.service(row, "s_");
            Appointment appointment = D1EntityMapper.appointment(row, "a_");
            appointment.setCustomer(customer);
            appointment.setVehicle(vehicle);
            appointment.setService(service);
            Repair repair = D1EntityMapper.repair(row, "r_");
            repair.setAppointment(appointment);
            return repair;
        }).toList();
    }

    private Object[] append(Object[] values, Object last) {
        Object[] result = java.util.Arrays.copyOf(values, values.length + 1);
        result[values.length] = last;
        return result;
    }
}
