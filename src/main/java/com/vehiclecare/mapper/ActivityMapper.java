package com.vehiclecare.mapper;

import com.vehiclecare.dto.ActivityResponse;
import com.vehiclecare.entity.Activity;

public final class ActivityMapper {

    private ActivityMapper() {
    }

    public static ActivityResponse toResponse(Activity activity) {
        return new ActivityResponse(
                activity.getId() == null ? null : activity.getId().toString(),
                activity.getMessage(),
                activity.getDate() == null ? null : activity.getDate().toString(),
                activity.getType()
        );
    }
}
