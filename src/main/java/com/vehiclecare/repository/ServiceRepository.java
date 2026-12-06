package com.vehiclecare.repository;

import com.vehiclecare.entity.Service;
import com.vehiclecare.service.D1DatabaseService;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class ServiceRepository extends D1RepositorySupport {

    public ServiceRepository(D1DatabaseService database) {
        super(database);
    }

    public java.util.Optional<Service> findById(UUID id) {
        return rows("SELECT " + D1EntityMapper.serviceColumns("s", "")
                + " FROM services s WHERE s.id = ?", id.toString()).stream()
                .findFirst().map(row -> D1EntityMapper.service(row, ""));
    }

    public List<Service> findAllByOrderByNameAsc() {
        return find("ORDER BY s.name ASC");
    }

    public List<Service> findByActiveTrueOrderByNameAsc() {
        return rows("SELECT " + D1EntityMapper.serviceColumns("s", "")
                + " FROM services s WHERE s.active = ? ORDER BY s.name ASC", true).stream()
                .map(row -> D1EntityMapper.service(row, "")).toList();
    }

    public Service save(Service service) {
        if (service.getId() == null) service.setId(UUID.randomUUID());
        if (service.getActive() == null) service.setActive(Boolean.TRUE);
        Object[] values = {service.getName(), service.getDescription(), service.getPrice(),
                service.getDurationMinutes(), service.getIcon(), service.getActive()};
        if (existsById("services", service.getId())) {
            execute("UPDATE services SET name = ?, description = ?, price = ?, duration_minutes = ?, icon = ?, "
                            + "active = ? WHERE id = ?", append(values, service.getId().toString()));
        } else {
            execute("INSERT INTO services (name, description, price, duration_minutes, icon, active, id) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)", append(values, service.getId().toString()));
        }
        return service;
    }

    public void delete(Service service) {
        execute("DELETE FROM services WHERE id = ?", service.getId().toString());
    }

    private List<Service> find(String where) {
        return rows("SELECT " + D1EntityMapper.serviceColumns("s", "") + " FROM services s " + where)
                .stream().map(row -> D1EntityMapper.service(row, "")).toList();
    }

    private Object[] append(Object[] values, Object last) {
        Object[] result = java.util.Arrays.copyOf(values, values.length + 1);
        result[values.length] = last;
        return result;
    }
}
