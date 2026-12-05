package com.vehiclecare.repository;

import com.vehiclecare.entity.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, UUID> {

    List<MaintenanceRecord> findByCustomerIdOrderByDateDesc(UUID customerId);

    List<MaintenanceRecord> findAllByOrderByDateDesc();

    Optional<MaintenanceRecord> findByAppointmentRef(String appointmentRef);

    boolean existsByAppointmentRef(String appointmentRef);

    boolean existsByAppointmentRefAndIdNot(String appointmentRef, UUID id);
}
