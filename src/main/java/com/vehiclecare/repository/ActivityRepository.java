package com.vehiclecare.repository;

import com.vehiclecare.entity.Activity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ActivityRepository extends JpaRepository<Activity, UUID> {

    @EntityGraph(attributePaths = "user")
    List<Activity> findByUserIdOrderByDateDesc(UUID userId);

    @EntityGraph(attributePaths = "user")
    List<Activity> findAllByOrderByDateDesc();
}
