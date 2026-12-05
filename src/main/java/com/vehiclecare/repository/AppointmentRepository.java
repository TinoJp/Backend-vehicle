package com.vehiclecare.repository;

import com.vehiclecare.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    List<Appointment> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    List<Appointment> findAllByOrderByCreatedAtDesc();

    List<Appointment> findByCustomerIdAndIdIn(UUID customerId, Collection<UUID> ids);

    Optional<Appointment> findByIdAndCustomerId(UUID id, UUID customerId);

    boolean existsByReference(String reference);
}
