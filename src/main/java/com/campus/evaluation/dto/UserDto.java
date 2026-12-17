package com.campus.evaluation.dto;

import com.campus.evaluation.entity.Role;

import java.time.LocalDateTime;
import java.util.Set;

public record UserDto(
        Long id,
        String username,
        String fullName,
        String email,
        String studentNo,
        Role role,
        boolean enabled,
        Long classId,
        String className,
        Long majorId,
        String majorName,
        Set<Long> advisedClassIds,
        Set<String> advisedClassNames,
        LocalDateTime createdAt
) {
}
