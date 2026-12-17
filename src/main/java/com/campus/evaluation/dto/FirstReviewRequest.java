package com.campus.evaluation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FirstReviewRequest(
        @NotNull ReviewDecision decision,
        @Size(max = 500) String comment
) {
}
