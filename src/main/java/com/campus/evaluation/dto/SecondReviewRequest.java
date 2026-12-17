package com.campus.evaluation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SecondReviewRequest(
        @NotNull ReviewDecision decision,
        @Size(max = 500) String comment,
        @DecimalMin("0.00") @Digits(integer = 5, fraction = 2) BigDecimal finalPoints
) {
}
