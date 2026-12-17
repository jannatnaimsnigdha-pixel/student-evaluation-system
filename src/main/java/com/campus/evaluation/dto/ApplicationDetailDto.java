package com.campus.evaluation.dto;

import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.entity.CategoryType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ApplicationDetailDto(
        Long id,
        Long studentId,
        String studentNo,
        String studentName,
        Long classId,
        String className,
        String majorName,
        Long categoryId,
        String categoryName,
        CategoryType categoryType,
        String title,
        String description,
        BigDecimal requestedPoints,
        BigDecimal finalPoints,
        ApplicationStatus status,
        LocalDateTime submittedAt,
        LocalDateTime updatedAt,
        String firstReviewerName,
        LocalDateTime firstReviewedAt,
        String firstComment,
        String secondReviewerName,
        LocalDateTime secondReviewedAt,
        String secondComment,
        List<AttachmentDto> attachments,
        List<ReviewHistoryDto> history,
        boolean canResubmit,
        boolean canFirstReview,
        boolean canSecondReview
) {
}
