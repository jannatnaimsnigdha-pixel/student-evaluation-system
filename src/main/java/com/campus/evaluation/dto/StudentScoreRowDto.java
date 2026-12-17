package com.campus.evaluation.dto;

import java.math.BigDecimal;

public record StudentScoreRowDto(
        Long studentId,
        String studentNo,
        String fullName,
        Long classId,
        String className,
        BigDecimal baseScore,
        BigDecimal bonusTotal,
        BigDecimal deductionTotal,
        BigDecimal totalScore
) {
}
