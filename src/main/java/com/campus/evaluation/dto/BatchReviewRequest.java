package com.campus.evaluation.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BatchReviewRequest(
        @NotEmpty List<Long> applicationIds,
        @NotNull ReviewDecision decision,
        @Size(max = 500) String comment
) {
}
