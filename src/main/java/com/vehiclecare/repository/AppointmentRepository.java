package com.vehiclecare.repository;

import com.vehiclecare.entity.Appointment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    @Override
    @EntityGraph(attributePaths = {"customer", "vehicle", "service"})
    Optional<Appointment> findById(UUID id);

    @EntityGraph(attributePaths = {"customer", "vehicle", "service"})
    List<Appointment> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    @EntityGraph(attributePaths = {"customer", "vehicle", "service"})
    List<Appointment> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"customer", "vehicle", "service"})
    List<Appointment> findByCustomerIdAndIdIn(UUID customerId, Collection<UUID> ids);

    @EntityGraph(attributePaths = {"customer", "vehicle", "service"})
    Optional<Appointment> findByIdAndCustomerId(UUID id, UUID customerId);

    boolean existsByReference(String reference);
}
