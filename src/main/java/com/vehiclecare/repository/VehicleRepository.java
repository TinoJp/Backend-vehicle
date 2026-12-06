package com.vehiclecare.repository;

import com.vehiclecare.entity.User;
import com.vehiclecare.entity.Vehicle;
import com.vehiclecare.service.D1DatabaseService;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class VehicleRepository extends D1RepositorySupport {

    public VehicleRepository(D1DatabaseService database) {
        super(database);
    }

    public Optional<Vehicle> findById(UUID id) {
        return find("WHERE v.id = ?", id.toString()).stream().findFirst();
    }

    public List<Vehicle> findByCustomerIdOrderByCreatedAtDesc(UUID customerId) {
        return find("WHERE v.customer_id = ? ORDER BY v.created_at DESC", customerId.toString());
    }

    public List<Vehicle> findAllByOrderByCreatedAtDesc() {
        return find("ORDER BY v.created_at DESC");
    }

    public Optional<Vehicle> findByIdAndCustomerId(UUID id, UUID customerId) {
        return find("WHERE v.id = ? AND v.customer_id = ?", id.toString(), customerId.toString())
                .stream().findFirst();
    }

    public boolean existsByRegistrationNumberIgnoreCase(String registrationNumber) {
        return !rows("SELECT id FROM vehicles WHERE LOWER(registration_number) = LOWER(?)",
                registrationNumber).isEmpty();
    }

    public boolean existsByRegistrationNumberIgnoreCaseAndIdNot(String registrationNumber, UUID id) {
        return !rows("SELECT id FROM vehicles WHERE LOWER(registration_number) = LOWER(?) AND id <> ?",
                registrationNumber, id.toString()).isEmpty();
    }

    public Vehicle save(Vehicle vehicle) {
        if (vehicle.getId() == null) vehicle.setId(UUID.randomUUID());
        if (vehicle.getCreatedAt() == null) vehicle.setCreatedAt(Instant.now());
        UUID customerId = vehicle.getCustomer().getId();
        Object[] values = {
                customerId.toString(), vehicle.getRegistrationNumber(), vehicle.getMake(), vehicle.getModel(),
                vehicle.getYear(), vehicle.getColor(), vehicle.getFuelType(), vehicle.getMileage(),
                vehicle.getImageUrl(), vehicle.getRetrievalLocation(), vehicle.getCreatedAt().toString()
        };
        if (existsById("vehicles", vehicle.getId())) {
            execute("UPDATE vehicles SET customer_id = ?, registration_number = ?, make = ?, model = ?, "
                            + "model_year = ?, color = ?, fuel_type = ?, mileage = ?, image_url = ?, "
                            + "retrieval_location = ?, created_at = ? WHERE id = ?",
                    append(values, vehicle.getId().toString()));
        } else {
            execute("INSERT INTO vehicles (customer_id, registration_number, make, model, model_year, color, "
                            + "fuel_type, mileage, image_url, retrieval_location, created_at, id) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    append(values, vehicle.getId().toString()));
        }
        return vehicle;
    }

    public void delete(Vehicle vehicle) {
        execute("DELETE FROM vehicles WHERE id = ?", vehicle.getId().toString());
    }

    private List<Vehicle> find(String where) {
        return find(where, new Object[0]);
    }

    private List<Vehicle> find(String where, Object... params) {
        String sql = "SELECT " + D1EntityMapper.vehicleColumns("v", "v_") + ", "
                + D1EntityMapper.userColumns("u", "u_")
                + " FROM vehicles v JOIN users u ON u.id = v.customer_id " + where;
        return rows(sql, params).stream().map(row -> {
            Vehicle vehicle = D1EntityMapper.vehicle(row, "v_");
            User customer = D1EntityMapper.user(row, "u_");
            vehicle.setCustomer(customer);
            return vehicle;
        }).toList();
    }

    private Object[] append(Object[] values, Object last) {
        Object[] result = java.util.Arrays.copyOf(values, values.length + 1);
        result[values.length] = last;
        return result;
    }
}
