package com.campus.evaluation.service;

import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * Central place for the role-based data-scope rules. Controllers repeat role
 * checks with @PreAuthorize, while this service protects the actual data.
 */
@Service
public class AccessScopeService {

    public boolean isAdmin(User actor) {
        return actor.getRole() == Role.ADMIN;
    }

    public boolean isAdvisorFor(User actor, User student) {
        if (actor.getRole() != Role.ADVISOR || student.getClassGroup() == null) {
            return false;
        }
        Long classId = student.getClassGroup().getId();
        return actor.getAdvisedClasses().stream()
                .map(SchoolClass::getId)
                .anyMatch(id -> Objects.equals(id, classId));
    }

    public boolean isClassRepFor(User actor, User student) {
        return actor.getRole() == Role.CLASS_REP
                && actor.getClassGroup() != null
                && student.getClassGroup() != null
                && Objects.equals(actor.getClassGroup().getId(), student.getClassGroup().getId());
    }

    public void assertCanReviewFirst(User actor, User student) {
        if (!isClassRepFor(actor, student)) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "Only the class representative of this class can perform first-tier review.");
        }
    }

    public void assertCanReviewSecond(User actor, User student) {
        if (!isAdvisorFor(actor, student)) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "Only an advisor assigned to this class can perform second-tier review.");
        }
    }

    public void assertCanManageScores(User actor, User student) {
        if (!isAdmin(actor) && !isAdvisorFor(actor, student)) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "Only an administrator or an advisor assigned to this class can manage scores.");
        }
    }

    public void assertCanViewScore(User actor, User student) {
        boolean self = Objects.equals(actor.getId(), student.getId());
        if (!self && !isAdmin(actor) && !isAdvisorFor(actor, student)) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "You do not have permission to view this student's evaluation.");
        }
    }

    public void assertCanViewApplication(User actor, User student) {
        boolean self = Objects.equals(actor.getId(), student.getId());
        if (!self && !isAdmin(actor) && !isClassRepFor(actor, student) && !isAdvisorFor(actor, student)) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "You do not have permission to view this application.");
        }
    }

    public void assertCanViewClassRanking(User actor, Long classId) {
        boolean allowed = isAdmin(actor)
                || (actor.getRole() == Role.ADVISOR
                && actor.getAdvisedClasses().stream().map(SchoolClass::getId).anyMatch(id -> Objects.equals(id, classId)));
        if (!allowed) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "You do not have permission to view this class ranking.");
        }
    }

    public void assertCanManageClassScores(User actor, Long classId) {
        boolean allowed = isAdmin(actor)
                || (actor.getRole() == Role.ADVISOR
                && actor.getAdvisedClasses().stream().map(SchoolClass::getId).anyMatch(id -> Objects.equals(id, classId)));
        if (!allowed) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "You do not have permission to manage scores for this class.");
        }
    }
}
