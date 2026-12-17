package com.campus.evaluation.dto;

import com.campus.evaluation.entity.ApplicationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ApplicationSummaryDto(
        Long id,
        Long studentId,
        String studentName,
        String studentNo,
        Long classId,
        String className,
        Long categoryId,
        String categoryName,
        String title,
        BigDecimal requestedPoints,
        BigDecimal finalPoints,
        ApplicationStatus status,
        LocalDateTime submittedAt,
        int attachmentCount,
        String firstComment,
        String secondComment
) {
}
