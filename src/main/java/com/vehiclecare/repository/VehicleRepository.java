package com.vehiclecare.repository;

import com.vehiclecare.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    List<Vehicle> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    List<Vehicle> findAllByOrderByCreatedAtDesc();

    Optional<Vehicle> findByIdAndCustomerId(UUID id, UUID customerId);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    boolean existsByRegistrationNumberIgnoreCaseAndIdNot(String registrationNumber, UUID id);
}
