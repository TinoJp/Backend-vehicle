package com.vehiclecare.service;

import com.vehiclecare.dto.ActivityRequest;
import com.vehiclecare.dto.ActivityResponse;
import com.vehiclecare.entity.Activity;
import com.vehiclecare.entity.User;
import com.vehiclecare.mapper.ActivityMapper;
import com.vehiclecare.repository.ActivityRepository;
import com.vehiclecare.repository.UserRepository;
import com.vehiclecare.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
public class ActivityService {

    private static final Set<String> VALID_TYPES = Set.of("info", "success", "warning");

    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;

    public ActivityService(ActivityRepository activityRepository, UserRepository userRepository) {
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Activity log(User user, String message, String type) {
        Activity activity = new Activity();
        activity.setUser(user);
        activity.setMessage(message);
        activity.setType(normalizeType(type));
        activity.setDate(Instant.now());
        return activityRepository.save(activity);
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> listForCurrentUser() {
        List<Activity> activities = SecurityUtils.isAdmin()
                ? activityRepository.findAllByOrderByDateDesc()
                : activityRepository.findByUserIdOrderByDateDesc(SecurityUtils.currentUserId());
        return activities.stream().map(ActivityMapper::toResponse).toList();
    }

    @Transactional
    public ActivityResponse create(ActivityRequest request) {
        User user = userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> new com.vehiclecare.exception.NotFoundException("User account not found."));
        Activity activity = log(user, request.message().trim(), request.type());
        return ActivityMapper.toResponse(activity);
    }

    private String normalizeType(String type) {
        if (type == null || type.isBlank()) {
            return "info";
        }
        String normalized = type.trim().toLowerCase();
        if (!VALID_TYPES.contains(normalized)) {
            throw new com.vehiclecare.exception.BadRequestException(
                    "Activity type must be info, success or warning.");
        }
        return normalized;
    }
}
