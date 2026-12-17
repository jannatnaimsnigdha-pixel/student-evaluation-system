package com.campus.evaluation.dto;

import java.math.BigDecimal;

public record RankingRowDto(
        int rank,
        Long studentId,
        String studentNo,
        String fullName,
        Long classId,
        String className,
        Long majorId,
        String majorName,
        BigDecimal baseScore,
        BigDecimal bonusTotal,
        BigDecimal deductionTotal,
        BigDecimal totalScore
) {
}
