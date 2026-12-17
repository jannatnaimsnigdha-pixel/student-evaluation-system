package com.campus.evaluation.service;

import com.campus.evaluation.dto.ApplicationDetailDto;
import com.campus.evaluation.dto.ApplicationSummaryDto;
import com.campus.evaluation.dto.AttachmentDto;
import com.campus.evaluation.dto.ReviewHistoryDto;
import com.campus.evaluation.entity.ApplicationAttachment;
import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.entity.BonusApplication;
import com.campus.evaluation.entity.ReviewHistory;
import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class ApplicationMapper {

    public ApplicationSummaryDto toSummary(BonusApplication application) {
        User student = application.getStudent();
        SchoolClass schoolClass = student.getClassGroup();
        return new ApplicationSummaryDto(
                application.getId(),
                student.getId(),
                student.getFullName(),
                student.getStudentNo(),
                schoolClass == null ? null : schoolClass.getId(),
                schoolClass == null ? null : schoolClass.getName(),
                application.getCategory().getId(),
                application.getCategory().getName(),
                application.getTitle(),
                application.getRequestedPoints(),
                application.getFinalPoints(),
                application.getStatus(),
                application.getSubmittedAt(),
                application.getAttachments().size(),
                application.getFirstComment(),
                application.getSecondComment()
        );
    }

    public ApplicationDetailDto toDetail(BonusApplication application, User actor, AccessScopeService scope) {
        User student = application.getStudent();
        SchoolClass schoolClass = student.getClassGroup();
        boolean isOwner = Objects.equals(actor.getId(), student.getId());
        boolean resubmittable = isOwner && actor.getRole() == Role.STUDENT
                && application.getStatus() == ApplicationStatus.RETURNED;
        boolean firstReview = actor.getRole() == Role.CLASS_REP
                && application.getStatus() == ApplicationStatus.PENDING_FIRST
                && scope.isClassRepFor(actor, student);
        boolean secondReview = actor.getRole() == Role.ADVISOR
                && application.getStatus() == ApplicationStatus.PENDING_SECOND
                && scope.isAdvisorFor(actor, student);

        List<AttachmentDto> attachments = application.getAttachments().stream().map(this::toAttachment).toList();
        List<ReviewHistoryDto> history = application.getHistories().stream().map(this::toHistory).toList();

        return new ApplicationDetailDto(
                application.getId(),
                student.getId(),
                student.getStudentNo(),
                student.getFullName(),
                schoolClass == null ? null : schoolClass.getId(),
                schoolClass == null ? null : schoolClass.getName(),
                schoolClass == null ? null : schoolClass.getMajor().getName(),
                application.getCategory().getId(),
                application.getCategory().getName(),
                application.getCategory().getType(),
                application.getTitle(),
                application.getDescription(),
                application.getRequestedPoints(),
                application.getFinalPoints(),
                application.getStatus(),
                application.getSubmittedAt(),
                application.getUpdatedAt(),
                application.getFirstReviewer() == null ? null : application.getFirstReviewer().getFullName(),
                application.getFirstReviewedAt(),
                application.getFirstComment(),
                application.getSecondReviewer() == null ? null : application.getSecondReviewer().getFullName(),
                application.getSecondReviewedAt(),
                application.getSecondComment(),
                attachments,
                history,
                resubmittable,
                firstReview,
                secondReview
        );
    }

    private AttachmentDto toAttachment(ApplicationAttachment attachment) {
        return new AttachmentDto(
                attachment.getId(),
                attachment.getOriginalFileName(),
                attachment.getContentType(),
                attachment.getSizeBytes(),
                attachment.getUploadedAt(),
                "/api/attachments/" + attachment.getId() + "/download"
        );
    }

    private ReviewHistoryDto toHistory(ReviewHistory history) {
        return new ReviewHistoryDto(
                history.getId(),
                history.getAction(),
                history.getReviewer() == null ? "System" : history.getReviewer().getFullName(),
                history.getComment(),
                history.getCreatedAt()
        );
    }
}
