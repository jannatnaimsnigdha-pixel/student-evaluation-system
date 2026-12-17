package com.campus.evaluation.dto;

import java.math.BigDecimal;
import java.util.List;

public record OverviewStatsDto(
        long studentCount,
        long classCount,
        long applicationCount,
        long pendingFirst,
        long pendingSecond,
        long approved,
        long rejected,
        long returned,
        BigDecimal totalApprovedBonus,
        BigDecimal totalDeductions,
        BigDecimal averageTotal,
        BigDecimal highestTotal,
        List<StatusCountDto> statusDistribution,
        List<ClassAverageDto> classAverages
) {
}
