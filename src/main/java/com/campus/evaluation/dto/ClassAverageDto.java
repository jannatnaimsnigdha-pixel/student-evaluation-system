package com.campus.evaluation.dto;

import java.math.BigDecimal;

public record ClassAverageDto(
        Long classId,
        String className,
        long studentCount,
        BigDecimal averageTotal
) {
}
