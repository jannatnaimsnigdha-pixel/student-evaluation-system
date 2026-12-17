package com.campus.evaluation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MajorRequest(
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 100) String name
) {
}
