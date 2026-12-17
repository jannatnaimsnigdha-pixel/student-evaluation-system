package com.campus.evaluation.entity;

/**
 * System roles. Each account has exactly one role, which keeps the review
 * workflow and data scope unambiguous.
 */
public enum Role {
    ADMIN,
    ADVISOR,
    CLASS_REP,
    STUDENT
}
