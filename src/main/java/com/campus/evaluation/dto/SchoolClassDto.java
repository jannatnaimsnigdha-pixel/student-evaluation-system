package com.campus.evaluation.dto;

public record SchoolClassDto(
        Long id,
        String code,
        String name,
        Long majorId,
        String majorName,
        long studentCount
) {
}
