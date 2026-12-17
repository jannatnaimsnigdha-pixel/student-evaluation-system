package com.campus.evaluation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BonusItemDto(
        Long applicationId,
        String title,
        Long categoryId,
        String categoryName,
        BigDecimal requestedPoints,
        BigDecimal finalPoints,
        LocalDateTime approvedAt
) {
}
