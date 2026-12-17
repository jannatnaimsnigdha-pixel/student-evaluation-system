package com.campus.evaluation.dto;

import com.campus.evaluation.entity.ReviewAction;

import java.time.LocalDateTime;

public record ReviewHistoryDto(
        Long id,
        ReviewAction action,
        String reviewerName,
        String comment,
        LocalDateTime createdAt
) {
}
