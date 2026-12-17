package com.campus.evaluation.dto;

import java.math.BigDecimal;
import java.util.List;

public record StudentScoreDetailDto(
        Long studentId,
        String studentNo,
        String fullName,
        Long classId,
        String className,
        Long majorId,
        String majorName,
        BigDecimal baseScore,
        BigDecimal approvedBonusTotal,
        BigDecimal deductionTotal,
        BigDecimal totalScore,
        Integer classRank,
        Integer majorRank,
        int classSize,
        int majorSize,
        List<BonusItemDto> bonusItems,
        List<DeductionDto> deductionItems
) {
}
