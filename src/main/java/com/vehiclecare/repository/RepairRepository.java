package com.vehiclecare.repository;

import com.vehiclecare.entity.Repair;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepairRepository extends JpaRepository<Repair, UUID> {

    Optional<Repair> findByAppointmentId(UUID appointmentId);

    boolean existsByAppointmentId(UUID appointmentId);

    List<Repair> findAllByOrderByUpdatedAtDesc();

    List<Repair> findAllByAppointmentIdInOrderByUpdatedAtDesc(Collection<UUID> appointmentIds);

    List<Repair> findAllByAppointmentCustomerIdOrderByUpdatedAtDesc(UUID customerId);
}
