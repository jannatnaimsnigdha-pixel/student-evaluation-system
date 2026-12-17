package com.campus.evaluation.dto;

import com.campus.evaluation.entity.CategoryType;

import java.math.BigDecimal;

public record CategoryDto(
        Long id,
        String name,
        CategoryType type,
        BigDecimal defaultPoints,
        BigDecimal maxPoints,
        boolean active,
        String description,
        int sortOrder
) {
}
