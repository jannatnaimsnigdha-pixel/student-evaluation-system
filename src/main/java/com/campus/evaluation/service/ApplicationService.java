package com.campus.evaluation.service;

import com.campus.evaluation.config.UploadProperties;
import com.campus.evaluation.dto.ApplicationDetailDto;
import com.campus.evaluation.dto.ApplicationSummaryDto;
import com.campus.evaluation.entity.ApplicationAttachment;
import com.campus.evaluation.entity.ApplicationStatus;
import com.campus.evaluation.entity.BonusApplication;
import com.campus.evaluation.entity.CategoryType;
import com.campus.evaluation.entity.EvaluationCategory;
import com.campus.evaluation.entity.ReviewAction;
import com.campus.evaluation.entity.ReviewHistory;
import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.exception.BusinessException;
import com.campus.evaluation.repository.BonusApplicationRepository;
import com.campus.evaluation.repository.EvaluationCategoryRepository;
import com.campus.evaluation.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class ApplicationService {

    private static final List<ApplicationStatus> ACTIVE_STATUSES = List.of(
            ApplicationStatus.PENDING_FIRST,
            ApplicationStatus.PENDING_SECOND,
            ApplicationStatus.APPROVED,
            ApplicationStatus.RETURNED
    );

    private final BonusApplicationRepository applicationRepository;
    private final EvaluationCategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final UploadProperties uploadProperties;
    private final CurrentUserService currentUserService;
    private final AccessScopeService accessScopeService;
    private final ApplicationMapper applicationMapper;

    public ApplicationService(BonusApplicationRepository applicationRepository,
                              EvaluationCategoryRepository categoryRepository,
                              UserRepository userRepository, FileStorageService fileStorageService,
                              UploadProperties uploadProperties, CurrentUserService currentUserService,
                              AccessScopeService accessScopeService, ApplicationMapper applicationMapper) {
        this.applicationRepository = applicationRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.uploadProperties = uploadProperties;
        this.currentUserService = currentUserService;
        this.accessScopeService = accessScopeService;
        this.applicationMapper = applicationMapper;
    }

    @Transactional(readOnly = true)
    public List<ApplicationSummaryDto> listMine() {
        User actor = requireStudent(currentUserService.requireCurrentUser());
        return applicationRepository.findByStudentIdOrderBySubmittedAtDescIdDesc(actor.getId()).stream()
                .map(applicationMapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationSummaryDto> listForFirstReview(ApplicationStatus status) {
        User actor = currentUserService.requireCurrentUser();
        if (actor.getRole() != Role.CLASS_REP || actor.getClassGroup() == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "Only a class representative can access the first-tier review queue.");
        }
        return applicationRepository.findByStudent_ClassGroup_IdOrderBySubmittedAtDescIdDesc(
                        actor.getClassGroup().getId()).stream()
                .filter(application -> status == null || application.getStatus() == status)
                .map(applicationMapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationSummaryDto> listForSecondReview(ApplicationStatus status) {
        User actor = currentUserService.requireCurrentUser();
        if (actor.getRole() != Role.ADVISOR) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "Only an advisor can access the second-tier review queue.");
        }
        List<Long> classIds = actor.getAdvisedClasses().stream().map(SchoolClass::getId).toList();
        if (classIds.isEmpty()) {
            return List.of();
        }
        return applicationRepository.findByStudent_ClassGroup_IdInOrderBySubmittedAtDescIdDesc(classIds).stream()
                .filter(application -> status == null || application.getStatus() == status)
                .map(applicationMapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public ApplicationDetailDto get(Long id) {
        User actor = currentUserService.requireCurrentUser();
        BonusApplication application = requireApplication(id);
        accessScopeService.assertCanViewApplication(actor, application.getStudent());
        return applicationMapper.toDetail(application, actor, accessScopeService);
    }

    @Transactional
    public ApplicationDetailDto create(Long categoryId, String title, String description, BigDecimal requestedPoints,
                                       List<MultipartFile> attachments) {
        User actor = requireStudent(currentUserService.requireCurrentUser());
        User lockedStudent = userRepository.findByIdForUpdate(actor.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Student account not found."));
        requireStudent(lockedStudent);
        if (lockedStudent.getClassGroup() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "A class must be assigned to your account before you can submit an application.");
        }
        EvaluationCategory category = requireBonusCategory(categoryId, null);
        validateFields(title, description, requestedPoints, category);
        if (attachments == null || attachments.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "At least one supporting attachment is required.");
        }
        if (attachments.size() > uploadProperties.getMaxFiles()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "At most " + uploadProperties.getMaxFiles() + " attachments are allowed.");
        }
        String cleanTitle = title.trim();
        if (applicationRepository.existsByStudentIdAndCategoryIdAndTitleIgnoreCaseAndStatusIn(
                lockedStudent.getId(), category.getId(), cleanTitle, ACTIVE_STATUSES)) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "An active application with this title already exists for this category.");
        }

        List<FileStorageService.StoredFile> storedFiles = fileStorageService.storeAll(attachments);
        try {
            BonusApplication application = new BonusApplication();
            application.setStudent(lockedStudent);
            application.setCategory(category);
            application.setTitle(cleanTitle);
            application.setDescription(description.trim());
            application.setRequestedPoints(requestedPoints);
            application.setStatus(ApplicationStatus.PENDING_FIRST);
            application.setSubmittedAt(LocalDateTime.now());
            for (FileStorageService.StoredFile storedFile : storedFiles) {
                application.addAttachment(toAttachment(storedFile));
            }
            application.addHistory(new ReviewHistory(ReviewAction.SUBMIT, lockedStudent, null));
            BonusApplication saved = applicationRepository.saveAndFlush(application);
            return applicationMapper.toDetail(saved, actor, accessScopeService);
        } catch (RuntimeException ex) {
            storedFiles.forEach(file -> fileStorageService.deleteQuietly(file.storedFileName()));
            throw ex;
        }
    }

    @Transactional
    public ApplicationDetailDto resubmit(Long id, Long categoryId, String title, String description,
                                         BigDecimal requestedPoints, List<MultipartFile> attachments) {
        User actor = requireStudent(currentUserService.requireCurrentUser());
        User lockedStudent = userRepository.findByIdForUpdate(actor.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Student account not found."));
        BonusApplication application = requireApplicationForUpdate(id);
        if (!Objects.equals(application.getStudent().getId(), lockedStudent.getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only the owner can resubmit this application.");
        }
        if (application.getStatus() != ApplicationStatus.RETURNED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Only returned applications can be edited and resubmitted.");
        }
        EvaluationCategory category = requireBonusCategory(categoryId, application.getCategory().getId());
        validateFields(title, description, requestedPoints, category);
        String cleanTitle = title.trim();
        List<ApplicationStatus> active = new ArrayList<>(ACTIVE_STATUSES);
        if (application.getStatus() == ApplicationStatus.RETURNED) {
            active = new ArrayList<>(ACTIVE_STATUSES);
        }
        if (applicationRepository.existsByStudentIdAndCategoryIdAndTitleIgnoreCaseAndStatusInAndIdNot(
                lockedStudent.getId(), category.getId(), cleanTitle, active, application.getId())) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "An active application with this title already exists for this category.");
        }
        int newCount = attachments == null ? 0 : attachments.size();
        int existingCount = application.getAttachments().size();
        if (existingCount + newCount > uploadProperties.getMaxFiles()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "At most " + uploadProperties.getMaxFiles() + " attachments are allowed.");
        }
        if (existingCount + newCount == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "At least one supporting attachment is required.");
        }

        List<FileStorageService.StoredFile> storedFiles = fileStorageService.storeAll(attachments);
        try {
            application.setCategory(category);
            application.setTitle(cleanTitle);
            application.setDescription(description.trim());
            application.setRequestedPoints(requestedPoints);
            application.setFinalPoints(null);
            application.setStatus(ApplicationStatus.PENDING_FIRST);
            application.setSubmittedAt(LocalDateTime.now());
            application.setFirstReviewer(null);
            application.setFirstReviewedAt(null);
            application.setFirstComment(null);
            application.setSecondReviewer(null);
            application.setSecondReviewedAt(null);
            application.setSecondComment(null);
            for (FileStorageService.StoredFile storedFile : storedFiles) {
                application.addAttachment(toAttachment(storedFile));
            }
            application.addHistory(new ReviewHistory(ReviewAction.RESUBMIT, lockedStudent, null));
            BonusApplication saved = applicationRepository.saveAndFlush(application);
            return applicationMapper.toDetail(saved, actor, accessScopeService);
        } catch (RuntimeException ex) {
            storedFiles.forEach(file -> fileStorageService.deleteQuietly(file.storedFileName()));
            throw ex;
        }
    }

    @Transactional
    public ApplicationDetailDto removeAttachment(Long applicationId, Long attachmentId) {
        User actor = requireStudent(currentUserService.requireCurrentUser());
        BonusApplication application = requireApplicationForUpdate(applicationId);
        if (!Objects.equals(application.getStudent().getId(), actor.getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only the owner can change these attachments.");
        }
        if (application.getStatus() != ApplicationStatus.RETURNED) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Attachments can only be removed while an application is returned.");
        }
        if (application.getAttachments().size() <= 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "At least one attachment must remain on the application.");
        }
        ApplicationAttachment attachment = application.getAttachments().stream()
                .filter(item -> Objects.equals(item.getId(), attachmentId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attachment not found."));
        String storedName = attachment.getStoredFileName();
        application.removeAttachment(attachment);
        applicationRepository.saveAndFlush(application);
        fileStorageService.deleteQuietly(storedName);
        return applicationMapper.toDetail(application, actor, accessScopeService);
    }

    private ApplicationAttachment toAttachment(FileStorageService.StoredFile storedFile) {
        ApplicationAttachment attachment = new ApplicationAttachment();
        attachment.setOriginalFileName(storedFile.originalFileName());
        attachment.setStoredFileName(storedFile.storedFileName());
        attachment.setContentType(storedFile.contentType());
        attachment.setSizeBytes(storedFile.sizeBytes());
        return attachment;
    }

    private EvaluationCategory requireBonusCategory(Long categoryId, Long currentCategoryId) {
        EvaluationCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "The selected category does not exist."));
        if (category.getType() != CategoryType.BONUS) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Only bonus categories can be used for student applications.");
        }
        boolean unchanged = currentCategoryId != null && Objects.equals(currentCategoryId, category.getId());
        if (!category.isActive() && !unchanged) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "The selected category is not active.");
        }
        return category;
    }

    private void validateFields(String title, String description, BigDecimal requestedPoints,
                                EvaluationCategory category) {
        if (title == null || title.trim().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Title is required.");
        }
        if (title.trim().length() > 150) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Title must be at most 150 characters.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Description is required.");
        }
        if (description.trim().length() > 1000) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Description must be at most 1000 characters.");
        }
        if (requestedPoints == null || requestedPoints.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Requested points must be greater than zero.");
        }
        if (requestedPoints.compareTo(category.getMaxPoints()) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Requested points cannot exceed the category maximum of " + category.getMaxPoints() + ".");
        }
    }

    private User requireStudent(User user) {
        if (user.getRole() != Role.STUDENT) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only a student account can perform this action.");
        }
        return user;
    }

    private BonusApplication requireApplication(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Application not found."));
    }

    private BonusApplication requireApplicationForUpdate(Long id) {
        return applicationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Application not found."));
    }
}
