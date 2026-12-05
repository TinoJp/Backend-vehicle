package com.vehiclecare.repository;

import com.vehiclecare.entity.Activity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ActivityRepository extends JpaRepository<Activity, UUID> {

    List<Activity> findByUserIdOrderByDateDesc(UUID userId);

    List<Activity> findAllByOrderByDateDesc();
}
