package com.campus.evaluation.service;

import com.campus.evaluation.dto.UserDto;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.entity.User;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class UserMapper {

    public UserDto toDto(User user) {
        SchoolClass schoolClass = user.getClassGroup();
        Set<Long> advisedClassIds = user.getAdvisedClasses().stream()
                .map(SchoolClass::getId)
                .collect(Collectors.toSet());
        Set<String> advisedClassNames = user.getAdvisedClasses().stream()
                .map(SchoolClass::getName)
                .collect(Collectors.toSet());
        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getStudentNo(),
                user.getRole(),
                user.isEnabled(),
                schoolClass == null ? null : schoolClass.getId(),
                schoolClass == null ? null : schoolClass.getName(),
                schoolClass == null ? null : schoolClass.getMajor().getId(),
                schoolClass == null ? null : schoolClass.getMajor().getName(),
                advisedClassIds,
                advisedClassNames,
                user.getCreatedAt()
        );
    }
}
