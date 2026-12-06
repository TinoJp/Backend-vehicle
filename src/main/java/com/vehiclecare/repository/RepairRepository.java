package com.vehiclecare.repository;

import com.vehiclecare.entity.Repair;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepairRepository extends JpaRepository<Repair, UUID> {

    @Override
    @EntityGraph(attributePaths = {"appointment", "appointment.customer", "appointment.vehicle",
            "appointment.service"})
    Optional<Repair> findById(UUID id);

    @EntityGraph(attributePaths = {"appointment", "appointment.customer", "appointment.vehicle",
            "appointment.service"})
    Optional<Repair> findByAppointmentId(UUID appointmentId);

    boolean existsByAppointmentId(UUID appointmentId);

    @EntityGraph(attributePaths = {"appointment", "appointment.customer", "appointment.vehicle",
            "appointment.service"})
    List<Repair> findAllByOrderByUpdatedAtDesc();

    @EntityGraph(attributePaths = {"appointment", "appointment.customer", "appointment.vehicle",
            "appointment.service"})
    List<Repair> findAllByAppointmentIdInOrderByUpdatedAtDesc(Collection<UUID> appointmentIds);

    @EntityGraph(attributePaths = {"appointment", "appointment.customer", "appointment.vehicle",
            "appointment.service"})
    List<Repair> findAllByAppointmentCustomerIdOrderByUpdatedAtDesc(UUID customerId);
}
