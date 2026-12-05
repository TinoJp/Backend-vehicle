package com.vehiclecare.dto;

import java.math.BigDecimal;

public record ServiceResponse(
        String id,
        String name,
        String description,
        BigDecimal price,
        Integer durationMinutes,
        String icon,
        Boolean active
) {
}
