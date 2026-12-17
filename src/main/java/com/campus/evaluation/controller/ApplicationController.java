package com.campus.evaluation.controller;

import com.campus.evaluation.dto.ApplicationDetailDto;
import com.campus.evaluation.dto.ApplicationSummaryDto;
import com.campus.evaluation.service.ApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ApplicationSummaryDto> myApplications() {
        return applicationService.listMine();
    }

    @GetMapping("/{id}")
    public ApplicationDetailDto get(@PathVariable Long id) {
        return applicationService.get(id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApplicationDetailDto> create(
            @RequestParam Long categoryId,
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam BigDecimal requestedPoints,
            @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.create(
                categoryId, title, description, requestedPoints, attachments));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ApplicationDetailDto resubmit(
            @PathVariable Long id,
            @RequestParam Long categoryId,
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam BigDecimal requestedPoints,
            @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments) {
        return applicationService.resubmit(id, categoryId, title, description, requestedPoints, attachments);
    }

    @DeleteMapping("/{id}/attachments/{attachmentId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApplicationDetailDto removeAttachment(@PathVariable Long id, @PathVariable Long attachmentId) {
        return applicationService.removeAttachment(id, attachmentId);
    }
}
