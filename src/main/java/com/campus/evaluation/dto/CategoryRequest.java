package com.campus.evaluation.dto;

import com.campus.evaluation.entity.CategoryType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CategoryRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull CategoryType type,
        @NotNull @DecimalMin("0.00") @Digits(integer = 5, fraction = 2) BigDecimal defaultPoints,
        @NotNull @DecimalMin("0.01") @Digits(integer = 5, fraction = 2) BigDecimal maxPoints,
        boolean active,
        @Size(max = 500) String description,
        int sortOrder
) {
}
