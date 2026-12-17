package com.campus.evaluation.dto;

public record MajorDto(
        Long id,
        String code,
        String name,
        long classCount
) {
}
