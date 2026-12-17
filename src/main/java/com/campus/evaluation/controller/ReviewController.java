package com.campus.evaluation.controller;

import com.campus.evaluation.dto.ApplicationDetailDto;
import com.campus.evaluation.dto.ApplicationSummaryDto;
import com.campus.evaluation.dto.BatchReviewRequest;
import com.campus.evaluation.dto.BatchReviewResponse;
import com.campus.evaluation.dto.FirstReviewRequest;
import com.campus.evaluation.dto.SecondReviewRequest;
import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.service.ApplicationService;
import com.campus.evaluation.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ApplicationService applicationService;
    private final ReviewService reviewService;

    public ReviewController(ApplicationService applicationService, ReviewService reviewService) {
        this.applicationService = applicationService;
        this.reviewService = reviewService;
    }

    @GetMapping("/first")
    @PreAuthorize("hasRole('CLASS_REP')")
    public List<ApplicationSummaryDto> firstQueue(@RequestParam(required = false) ApplicationStatus status) {
        return applicationService.listForFirstReview(status);
    }

    @GetMapping("/second")
    @PreAuthorize("hasRole('ADVISOR')")
    public List<ApplicationSummaryDto> secondQueue(@RequestParam(required = false) ApplicationStatus status) {
        return applicationService.listForSecondReview(status);
    }

    @PostMapping("/{id}/first")
    @PreAuthorize("hasRole('CLASS_REP')")
    public ApplicationDetailDto firstReview(@PathVariable Long id, @Valid @RequestBody FirstReviewRequest request) {
        return reviewService.firstReview(id, request);
    }

    @PostMapping("/{id}/second")
    @PreAuthorize("hasRole('ADVISOR')")
    public ApplicationDetailDto secondReview(@PathVariable Long id, @Valid @RequestBody SecondReviewRequest request) {
        return reviewService.secondReview(id, request);
    }

    @PostMapping("/batch/second")
    @PreAuthorize("hasRole('ADVISOR')")
    public BatchReviewResponse batchSecondReview(@Valid @RequestBody BatchReviewRequest request) {
        return reviewService.batchSecondReview(request);
    }
}
