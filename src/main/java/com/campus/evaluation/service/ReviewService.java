package com.campus.evaluation.service;

import com.campus.evaluation.dto.ApplicationDetailDto;
import com.campus.evaluation.dto.BatchReviewRequest;
import com.campus.evaluation.dto.BatchReviewResponse;
import com.campus.evaluation.dto.FirstReviewRequest;
import com.campus.evaluation.dto.ReviewDecision;
import com.campus.evaluation.dto.SecondReviewRequest;
import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.entity.BonusApplication;
import com.campus.evaluation.entity.EvaluationCategory;
import com.campus.evaluation.entity.ReviewAction;
import com.campus.evaluation.entity.ReviewHistory;
import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.exception.BusinessException;
import com.campus.evaluation.repository.BonusApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

@Service
public class ReviewService {

    private final BonusApplicationRepository applicationRepository;
    private final CurrentUserService currentUserService;
    private final AccessScopeService accessScopeService;
    private final ApplicationMapper applicationMapper;

    public ReviewService(BonusApplicationRepository applicationRepository,
                         CurrentUserService currentUserService, AccessScopeService accessScopeService,
                         ApplicationMapper applicationMapper) {
        this.applicationRepository = applicationRepository;
        this.currentUserService = currentUserService;
        this.accessScopeService = accessScopeService;
        this.applicationMapper = applicationMapper;
    }

    @Transactional
    public ApplicationDetailDto firstReview(Long id, FirstReviewRequest request) {
        User actor = currentUserService.requireCurrentUser();
        if (actor.getRole() != Role.CLASS_REP) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only a class representative can perform first-tier review.");
        }
        BonusApplication application = lockApplication(id);
        accessScopeService.assertCanReviewFirst(actor, application.getStudent());
        if (application.getStatus() != ApplicationStatus.PENDING_FIRST) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This application is no longer awaiting first-tier review.");
        }
        String comment = trimToNull(request.comment());
        application.setFirstReviewer(actor);
        application.setFirstReviewedAt(LocalDateTime.now());
        application.setFirstComment(comment);
        switch (request.decision()) {
            case APPROVE -> {
                application.setStatus(ApplicationStatus.PENDING_SECOND);
                application.addHistory(new ReviewHistory(ReviewAction.FIRST_APPROVE, actor, comment));
            }
            case REJECT -> {
                requireComment(comment, "A comment is required when rejecting an application.");
                application.setStatus(ApplicationStatus.REJECTED);
                application.setFinalPoints(null);
                application.addHistory(new ReviewHistory(ReviewAction.FIRST_REJECT, actor, comment));
            }
            case RETURN -> {
                requireComment(comment, "A comment is required when returning an application.");
                application.setStatus(ApplicationStatus.RETURNED);
                application.setFinalPoints(null);
                application.addHistory(new ReviewHistory(ReviewAction.FIRST_RETURN, actor, comment));
            }
        }
        BonusApplication saved = applicationRepository.saveAndFlush(application);
        return applicationMapper.toDetail(saved, actor, accessScopeService);
    }

    @Transactional
    public ApplicationDetailDto secondReview(Long id, SecondReviewRequest request) {
        User actor = currentUserService.requireCurrentUser();
        if (actor.getRole() != Role.ADVISOR) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only an advisor can perform second-tier review.");
        }
        BonusApplication application = lockApplication(id);
        accessScopeService.assertCanReviewSecond(actor, application.getStudent());
        if (application.getStatus() != ApplicationStatus.PENDING_SECOND) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This application is no longer awaiting second-tier review.");
        }
        String comment = trimToNull(request.comment());
        application.setSecondReviewer(actor);
        application.setSecondReviewedAt(LocalDateTime.now());
        application.setSecondComment(comment);
        switch (request.decision()) {
            case APPROVE -> {
                BigDecimal finalPoints = request.finalPoints();
                if (finalPoints == null || finalPoints.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST,
                            "Final points must be greater than zero when approving an application.");
                }
                if (finalPoints.compareTo(application.getCategory().getMaxPoints()) > 0) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST,
                            "Final points cannot exceed the category maximum of "
                                    + application.getCategory().getMaxPoints() + ".");
                }
                application.setFinalPoints(finalPoints);
                application.setStatus(ApplicationStatus.APPROVED);
                application.addHistory(new ReviewHistory(ReviewAction.SECOND_APPROVE, actor, comment));
            }
            case REJECT -> {
                requireComment(comment, "A comment is required when rejecting an application.");
                application.setStatus(ApplicationStatus.REJECTED);
                application.setFinalPoints(null);
                application.addHistory(new ReviewHistory(ReviewAction.SECOND_REJECT, actor, comment));
            }
            case RETURN -> {
                requireComment(comment, "A comment is required when returning an application.");
                application.setStatus(ApplicationStatus.RETURNED);
                application.setFinalPoints(null);
                application.addHistory(new ReviewHistory(ReviewAction.SECOND_RETURN, actor, comment));
            }
        }
        BonusApplication saved = applicationRepository.saveAndFlush(application);
        return applicationMapper.toDetail(saved, actor, accessScopeService);
    }

    @Transactional
    public BatchReviewResponse batchSecondReview(BatchReviewRequest request) {
        User actor = currentUserService.requireCurrentUser();
        if (actor.getRole() != Role.ADVISOR) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only an advisor can perform second-tier review.");
        }
        String comment = trimToNull(request.comment());
        if (request.decision() != ReviewDecision.APPROVE) {
            requireComment(comment, "A comment is required for batch reject or return.");
        }
        LinkedHashSet<Long> ids = new LinkedHashSet<>(request.applicationIds());
        List<BonusApplication> applications = new ArrayList<>();
        for (Long id : ids) {
            BonusApplication application = lockApplication(id);
            accessScopeService.assertCanReviewSecond(actor, application.getStudent());
            if (application.getStatus() != ApplicationStatus.PENDING_SECOND) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        "Application " + id + " is no longer awaiting second-tier review.");
            }
            if (request.decision() == ReviewDecision.APPROVE) {
                BigDecimal requested = application.getRequestedPoints();
                if (requested == null || requested.compareTo(BigDecimal.ZERO) <= 0
                        || requested.compareTo(application.getCategory().getMaxPoints()) > 0) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST,
                            "Application " + id + " has invalid requested points; review it individually.");
                }
            }
            applications.add(application);
        }
        LocalDateTime now = LocalDateTime.now();
        for (BonusApplication application : applications) {
            application.setSecondReviewer(actor);
            application.setSecondReviewedAt(now);
            application.setSecondComment(comment);
            switch (request.decision()) {
                case APPROVE -> {
                    application.setFinalPoints(application.getRequestedPoints());
                    application.setStatus(ApplicationStatus.APPROVED);
                    application.addHistory(new ReviewHistory(ReviewAction.SECOND_APPROVE, actor, comment));
                }
                case REJECT -> {
                    application.setFinalPoints(null);
                    application.setStatus(ApplicationStatus.REJECTED);
                    application.addHistory(new ReviewHistory(ReviewAction.SECOND_REJECT, actor, comment));
                }
                case RETURN -> {
                    application.setFinalPoints(null);
                    application.setStatus(ApplicationStatus.RETURNED);
                    application.addHistory(new ReviewHistory(ReviewAction.SECOND_RETURN, actor, comment));
                }
            }
        }
        applicationRepository.saveAllAndFlush(applications);
        String action = switch (request.decision()) {
            case APPROVE -> "approved";
            case REJECT -> "rejected";
            case RETURN -> "returned";
        };
        return new BatchReviewResponse(applications.size(), applications.size() + " application(s) were " + action + ".");
    }

    private BonusApplication lockApplication(Long id) {
        return applicationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Application not found."));
    }

    private void requireComment(String comment, String message) {
        if (comment == null || comment.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
