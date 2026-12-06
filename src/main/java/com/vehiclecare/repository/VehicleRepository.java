package com.vehiclecare.repository;

import com.vehiclecare.entity.Vehicle;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    @Override
    @EntityGraph(attributePaths = "customer")
    Optional<Vehicle> findById(UUID id);

    @EntityGraph(attributePaths = "customer")
    List<Vehicle> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    @EntityGraph(attributePaths = "customer")
    List<Vehicle> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "customer")
    Optional<Vehicle> findByIdAndCustomerId(UUID id, UUID customerId);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    boolean existsByRegistrationNumberIgnoreCaseAndIdNot(String registrationNumber, UUID id);
}
