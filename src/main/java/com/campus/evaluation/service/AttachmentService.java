package com.campus.evaluation.service;

import com.campus.evaluation.entity.ApplicationAttachment;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.exception.BusinessException;
import com.campus.evaluation.repository.ApplicationAttachmentRepository;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttachmentService {

    private final ApplicationAttachmentRepository attachmentRepository;
    private final CurrentUserService currentUserService;
    private final AccessScopeService accessScopeService;
    private final FileStorageService fileStorageService;

    public AttachmentService(ApplicationAttachmentRepository attachmentRepository,
                             CurrentUserService currentUserService, AccessScopeService accessScopeService,
                             FileStorageService fileStorageService) {
        this.attachmentRepository = attachmentRepository;
        this.currentUserService = currentUserService;
        this.accessScopeService = accessScopeService;
        this.fileStorageService = fileStorageService;
    }

    public record AttachmentDownload(String originalFileName, String contentType, long sizeBytes, Resource resource) {
    }

    @Transactional(readOnly = true)
    public AttachmentDownload download(Long attachmentId) {
        User actor = currentUserService.requireCurrentUser();
        ApplicationAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attachment not found."));
        accessScopeService.assertCanViewApplication(actor, attachment.getApplication().getStudent());
        Resource resource = fileStorageService.loadAsResource(attachment.getStoredFileName());
        return new AttachmentDownload(attachment.getOriginalFileName(), attachment.getContentType(),
                attachment.getSizeBytes(), resource);
    }
}
