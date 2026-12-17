-- ============================================================================
-- Student Comprehensive Evaluation & Conduct Credit Management System
-- Database initialization script (MySQL 8.0+)
--
-- Run as a MySQL user that can create databases and users:
--   mysql -u root -p < database/init.sql
--
-- The application then creates sample demo data on first startup.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS student_evaluation
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'eval_app'@'localhost' IDENTIFIED BY 'EvalApp@2026';
GRANT ALL PRIVILEGES ON student_evaluation.* TO 'eval_app'@'localhost';
FLUSH PRIVILEGES;

USE student_evaluation;

CREATE TABLE IF NOT EXISTS majors (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(30)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_majors_code (code),
    UNIQUE KEY uk_majors_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS school_classes (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(30)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    major_id    BIGINT       NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_school_classes_code (code),
    UNIQUE KEY uk_school_class_major_name (major_id, name),
    KEY idx_school_classes_major (major_id),
    CONSTRAINT fk_school_classes_major FOREIGN KEY (major_id) REFERENCES majors (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS users (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    username       VARCHAR(50)  NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    full_name      VARCHAR(100) NOT NULL,
    email          VARCHAR(150) DEFAULT NULL,
    student_no     VARCHAR(30)  DEFAULT NULL,
    role           VARCHAR(20)  NOT NULL,
    enabled        BIT(1)       NOT NULL,
    class_id       BIGINT       DEFAULT NULL,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username),
    UNIQUE KEY uk_users_student_no (student_no),
    KEY idx_users_class (class_id),
    CONSTRAINT fk_users_class FOREIGN KEY (class_id) REFERENCES school_classes (id),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'ADVISOR', 'CLASS_REP', 'STUDENT'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS advisor_classes (
    user_id   BIGINT NOT NULL,
    class_id  BIGINT NOT NULL,
    PRIMARY KEY (user_id, class_id),
    KEY idx_advisor_classes_class (class_id),
    CONSTRAINT fk_advisor_classes_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_advisor_classes_class FOREIGN KEY (class_id) REFERENCES school_classes (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS evaluation_categories (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    name            VARCHAR(100) NOT NULL,
    type            VARCHAR(20)  NOT NULL,
    default_points  DECIMAL(7,2) NOT NULL,
    max_points      DECIMAL(7,2) NOT NULL,
    active          BIT(1)       NOT NULL,
    description     VARCHAR(500) DEFAULT NULL,
    sort_order      INT          NOT NULL,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_evaluation_categories_name (name),
    CONSTRAINT chk_evaluation_categories_type CHECK (type IN ('BONUS', 'DEDUCTION'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS bonus_applications (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    student_id          BIGINT        NOT NULL,
    category_id         BIGINT        NOT NULL,
    title               VARCHAR(150)  NOT NULL,
    description         VARCHAR(1000) NOT NULL,
    requested_points    DECIMAL(7,2)  NOT NULL,
    final_points        DECIMAL(7,2)  DEFAULT NULL,
    status              VARCHAR(30)   NOT NULL,
    submitted_at        DATETIME(6)   NOT NULL,
    updated_at          DATETIME(6)   NOT NULL,
    first_reviewer_id   BIGINT        DEFAULT NULL,
    first_reviewed_at   DATETIME(6)   DEFAULT NULL,
    first_comment       VARCHAR(500)  DEFAULT NULL,
    second_reviewer_id  BIGINT        DEFAULT NULL,
    second_reviewed_at  DATETIME(6)   DEFAULT NULL,
    second_comment      VARCHAR(500)  DEFAULT NULL,
    version             BIGINT        NOT NULL,
    PRIMARY KEY (id),
    KEY idx_bonus_applications_student (student_id),
    KEY idx_bonus_applications_category (category_id),
    KEY idx_bonus_applications_first_reviewer (first_reviewer_id),
    KEY idx_bonus_applications_second_reviewer (second_reviewer_id),
    CONSTRAINT fk_bonus_applications_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_bonus_applications_category FOREIGN KEY (category_id) REFERENCES evaluation_categories (id),
    CONSTRAINT fk_bonus_applications_first_reviewer FOREIGN KEY (first_reviewer_id) REFERENCES users (id),
    CONSTRAINT fk_bonus_applications_second_reviewer FOREIGN KEY (second_reviewer_id) REFERENCES users (id),
    CONSTRAINT chk_bonus_applications_status CHECK (status IN ('PENDING_FIRST', 'PENDING_SECOND', 'APPROVED', 'REJECTED', 'RETURNED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS application_attachments (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    application_id      BIGINT       NOT NULL,
    original_file_name  VARCHAR(255) NOT NULL,
    stored_file_name    VARCHAR(255) NOT NULL,
    content_type        VARCHAR(100) DEFAULT NULL,
    size_bytes          BIGINT       NOT NULL,
    uploaded_at         DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_application_attachments_application (application_id),
    CONSTRAINT fk_application_attachments_application FOREIGN KEY (application_id) REFERENCES bonus_applications (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS review_history (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    application_id  BIGINT       NOT NULL,
    reviewer_id     BIGINT       DEFAULT NULL,
    action          VARCHAR(30)  NOT NULL,
    comment         VARCHAR(500) DEFAULT NULL,
    created_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_review_history_application (application_id),
    KEY idx_review_history_reviewer (reviewer_id),
    CONSTRAINT fk_review_history_application FOREIGN KEY (application_id) REFERENCES bonus_applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_review_history_reviewer FOREIGN KEY (reviewer_id) REFERENCES users (id),
    CONSTRAINT chk_review_history_action CHECK (action IN ('SUBMIT', 'RESUBMIT', 'FIRST_APPROVE', 'FIRST_REJECT', 'FIRST_RETURN', 'SECOND_APPROVE', 'SECOND_REJECT', 'SECOND_RETURN'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS base_scores (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    student_id     BIGINT       NOT NULL,
    score          DECIMAL(7,2) NOT NULL,
    updated_by_id  BIGINT       DEFAULT NULL,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_base_scores_student (student_id),
    KEY idx_base_scores_updated_by (updated_by_id),
    CONSTRAINT fk_base_scores_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_base_scores_updated_by FOREIGN KEY (updated_by_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS deduction_records (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    student_id      BIGINT       NOT NULL,
    category_id     BIGINT       NOT NULL,
    points          DECIMAL(7,2) NOT NULL,
    reason          VARCHAR(500) NOT NULL,
    recorded_by_id  BIGINT       DEFAULT NULL,
    recorded_at     DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_deduction_records_student (student_id),
    KEY idx_deduction_records_category (category_id),
    KEY idx_deduction_records_recorded_by (recorded_by_id),
    CONSTRAINT fk_deduction_records_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_deduction_records_category FOREIGN KEY (category_id) REFERENCES evaluation_categories (id),
    CONSTRAINT fk_deduction_records_recorded_by FOREIGN KEY (recorded_by_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
