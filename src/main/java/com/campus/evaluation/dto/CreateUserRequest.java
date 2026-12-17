package com.campus.evaluation.dto;

import com.campus.evaluation.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Size(max = 50) String username,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 100) String fullName,
        @Email @Size(max = 150) String email,
        @Size(max = 30) String studentNo,
        @NotNull Role role,
        Long classId,
        Set<Long> advisedClassIds,
        Boolean enabled
) {
}
