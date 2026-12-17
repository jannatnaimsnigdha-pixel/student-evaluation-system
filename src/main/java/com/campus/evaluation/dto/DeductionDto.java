package com.campus.evaluation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DeductionDto(
        Long id,
        Long studentId,
        Long categoryId,
        String categoryName,
        BigDecimal points,
        String reason,
        String recordedByName,
        LocalDateTime recordedAt
) {
}
