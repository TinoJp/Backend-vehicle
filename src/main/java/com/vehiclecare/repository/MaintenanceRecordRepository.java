package com.vehiclecare.repository;

import com.vehiclecare.entity.MaintenanceRecord;
import com.vehiclecare.entity.Service;
import com.vehiclecare.entity.User;
import com.vehiclecare.entity.Vehicle;
import com.vehiclecare.service.D1DatabaseService;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MaintenanceRecordRepository extends D1RepositorySupport {

    public MaintenanceRecordRepository(D1DatabaseService database) {
        super(database);
    }

    public Optional<MaintenanceRecord> findById(UUID id) {
        return find("WHERE m.id = ?", id.toString()).stream().findFirst();
    }

    public List<MaintenanceRecord> findByCustomerIdOrderByDateDesc(UUID customerId) {
        return find("WHERE m.customer_id = ? ORDER BY m.record_date DESC", customerId.toString());
    }

    public List<MaintenanceRecord> findAllByOrderByDateDesc() {
        return find("ORDER BY m.record_date DESC");
    }

    public Optional<MaintenanceRecord> findByAppointmentRef(String appointmentRef) {
        return find("WHERE m.appointment_ref = ?", appointmentRef).stream().findFirst();
    }

    public boolean existsByAppointmentRef(String appointmentRef) {
        return !rows("SELECT id FROM maintenance_records WHERE appointment_ref = ?", appointmentRef).isEmpty();
    }

    public boolean existsByAppointmentRefAndIdNot(String appointmentRef, UUID id) {
        return !rows("SELECT id FROM maintenance_records WHERE appointment_ref = ? AND id <> ?",
                appointmentRef, id.toString()).isEmpty();
    }

    public MaintenanceRecord save(MaintenanceRecord record) {
        if (record.getId() == null) record.setId(UUID.randomUUID());
        Object[] values = {record.getVehicle().getId().toString(), record.getCustomer().getId().toString(),
                record.getService().getId().toString(), record.getDate().toString(), record.getMileage(),
                record.getCost(), record.getMechanic(), record.getDescription(), record.getAppointmentRef()};
        if (existsById("maintenance_records", record.getId())) {
            execute("UPDATE maintenance_records SET vehicle_id = ?, customer_id = ?, service_id = ?, record_date = ?, "
                            + "mileage = ?, cost = ?, mechanic = ?, description = ?, appointment_ref = ? WHERE id = ?",
                    append(values, record.getId().toString()));
        } else {
            execute("INSERT INTO maintenance_records (vehicle_id, customer_id, service_id, record_date, mileage, cost, "
                            + "mechanic, description, appointment_ref, id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    append(values, record.getId().toString()));
        }
        return record;
    }

    public void delete(MaintenanceRecord record) {
        execute("DELETE FROM maintenance_records WHERE id = ?", record.getId().toString());
    }

    private List<MaintenanceRecord> find(String where, Object... params) {
        return rows(D1Sql.maintenance(where), params).stream().map(row -> {
            User customer = D1EntityMapper.user(row, "u_");
            Vehicle vehicle = D1EntityMapper.vehicle(row, "v_");
            vehicle.setCustomer(customer);
            Service service = D1EntityMapper.service(row, "s_");
            MaintenanceRecord record = D1EntityMapper.maintenance(row, "m_");
            record.setVehicle(vehicle);
            record.setCustomer(customer);
            record.setService(service);
            return record;
        }).toList();
    }

    private Object[] append(Object[] values, Object last) {
        Object[] result = java.util.Arrays.copyOf(values, values.length + 1);
        result[values.length] = last;
        return result;
    }
}
