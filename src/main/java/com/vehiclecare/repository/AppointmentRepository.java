package com.vehiclecare.repository;

import com.vehiclecare.entity.Appointment;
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
public class AppointmentRepository extends D1RepositorySupport {

    public AppointmentRepository(D1DatabaseService database) {
        super(database);
    }

    public Optional<Appointment> findById(UUID id) {
        return find("WHERE a.id = ?", id.toString()).stream().findFirst();
    }

    public List<Appointment> findByCustomerIdOrderByCreatedAtDesc(UUID customerId) {
        return find("WHERE a.customer_id = ? ORDER BY a.created_at DESC", customerId.toString());
    }

    public List<Appointment> findAllByOrderByCreatedAtDesc() {
        return find("ORDER BY a.created_at DESC");
    }

    public List<Appointment> findByCustomerIdAndIdIn(UUID customerId, Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        String placeholders = ids.stream().map(ignored -> "?").collect(Collectors.joining(", "));
        Object[] params = new Object[ids.size() + 1];
        params[0] = customerId.toString();
        int index = 1;
        for (UUID id : ids) params[index++] = id.toString();
        return find("WHERE a.customer_id = ? AND a.id IN (" + placeholders + ")", params);
    }

    public Optional<Appointment> findByIdAndCustomerId(UUID id, UUID customerId) {
        return find("WHERE a.id = ? AND a.customer_id = ?", id.toString(), customerId.toString())
                .stream().findFirst();
    }

    public boolean existsByReference(String reference) {
        return !rows("SELECT id FROM appointments WHERE reference = ?", reference).isEmpty();
    }

    public Appointment save(Appointment appointment) {
        if (appointment.getId() == null) appointment.setId(UUID.randomUUID());
        if (appointment.getCreatedAt() == null) appointment.setCreatedAt(Instant.now());
        Object[] values = {
                appointment.getReference(), appointment.getCustomer().getId().toString(),
                appointment.getVehicle().getId().toString(), appointment.getService().getId().toString(),
                appointment.getDate().toString(), appointment.getTime().toString(), appointment.getProblem(),
                appointment.getStatus().name(), appointment.getStatusNote(), appointment.getCreatedAt().toString()
        };
        if (existsById("appointments", appointment.getId())) {
            execute("UPDATE appointments SET reference = ?, customer_id = ?, vehicle_id = ?, service_id = ?, "
                            + "appointment_date = ?, appointment_time = ?, problem = ?, status = ?, status_note = ?, "
                            + "created_at = ? WHERE id = ?", append(values, appointment.getId().toString()));
        } else {
            execute("INSERT INTO appointments (reference, customer_id, vehicle_id, service_id, appointment_date, "
                            + "appointment_time, problem, status, status_note, created_at, id) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", append(values, appointment.getId().toString()));
        }
        return appointment;
    }

    private List<Appointment> find(String where, Object... params) {
        return rows(D1Sql.appointments(where), params).stream().map(row -> {
            User customer = D1EntityMapper.user(row, "u_");
            Vehicle vehicle = D1EntityMapper.vehicle(row, "v_");
            vehicle.setCustomer(customer);
            Service service = D1EntityMapper.service(row, "s_");
            Appointment appointment = D1EntityMapper.appointment(row, "a_");
            appointment.setCustomer(customer);
            appointment.setVehicle(vehicle);
            appointment.setService(service);
            return appointment;
        }).toList();
    }

    private Object[] append(Object[] values, Object last) {
        Object[] result = java.util.Arrays.copyOf(values, values.length + 1);
        result[values.length] = last;
        return result;
    }
}
