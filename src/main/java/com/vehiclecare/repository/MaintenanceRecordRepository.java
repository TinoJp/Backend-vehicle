package com.vehiclecare.repository;

import com.vehiclecare.entity.MaintenanceRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, UUID> {

    @Override
    @EntityGraph(attributePaths = {"vehicle", "customer", "service"})
    Optional<MaintenanceRecord> findById(UUID id);

    @EntityGraph(attributePaths = {"vehicle", "customer", "service"})
    List<MaintenanceRecord> findByCustomerIdOrderByDateDesc(UUID customerId);

    @EntityGraph(attributePaths = {"vehicle", "customer", "service"})
    List<MaintenanceRecord> findAllByOrderByDateDesc();

    @EntityGraph(attributePaths = {"vehicle", "customer", "service"})
    Optional<MaintenanceRecord> findByAppointmentRef(String appointmentRef);

    boolean existsByAppointmentRef(String appointmentRef);

    boolean existsByAppointmentRefAndIdNot(String appointmentRef, UUID id);
}
