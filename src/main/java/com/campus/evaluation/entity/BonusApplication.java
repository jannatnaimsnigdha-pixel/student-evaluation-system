package com.campus.evaluation.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bonus_applications")
public class BonusApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private EvaluationCategory category;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "requested_points", nullable = false, precision = 7, scale = 2)
    private BigDecimal requestedPoints;

    @Column(name = "final_points", precision = 7, scale = 2)
    private BigDecimal finalPoints;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private ApplicationStatus status = ApplicationStatus.PENDING_FIRST;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "first_reviewer_id")
    private User firstReviewer;

    @Column(name = "first_reviewed_at")
    private LocalDateTime firstReviewedAt;

    @Column(name = "first_comment", length = 500)
    private String firstComment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "second_reviewer_id")
    private User secondReviewer;

    @Column(name = "second_reviewed_at")
    private LocalDateTime secondReviewedAt;

    @Column(name = "second_comment", length = 500)
    private String secondComment;

    @Version
    @Column(nullable = false)
    private Long version;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<ApplicationAttachment> attachments = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<ReviewHistory> histories = new ArrayList<>();

    public BonusApplication() {
    }

    public void addAttachment(ApplicationAttachment attachment) {
        attachments.add(attachment);
        attachment.setApplication(this);
    }

    public void removeAttachment(ApplicationAttachment attachment) {
        attachments.remove(attachment);
        attachment.setApplication(null);
    }

    public void addHistory(ReviewHistory history) {
        histories.add(history);
        history.setApplication(this);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getStudent() {
        return student;
    }

    public void setStudent(User student) {
        this.student = student;
    }

    public EvaluationCategory getCategory() {
        return category;
    }

    public void setCategory(EvaluationCategory category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getRequestedPoints() {
        return requestedPoints;
    }

    public void setRequestedPoints(BigDecimal requestedPoints) {
        this.requestedPoints = requestedPoints;
    }

    public BigDecimal getFinalPoints() {
        return finalPoints;
    }

    public void setFinalPoints(BigDecimal finalPoints) {
        this.finalPoints = finalPoints;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public User getFirstReviewer() {
        return firstReviewer;
    }

    public void setFirstReviewer(User firstReviewer) {
        this.firstReviewer = firstReviewer;
    }

    public LocalDateTime getFirstReviewedAt() {
        return firstReviewedAt;
    }

    public void setFirstReviewedAt(LocalDateTime firstReviewedAt) {
        this.firstReviewedAt = firstReviewedAt;
    }

    public String getFirstComment() {
        return firstComment;
    }

    public void setFirstComment(String firstComment) {
        this.firstComment = firstComment;
    }

    public User getSecondReviewer() {
        return secondReviewer;
    }

    public void setSecondReviewer(User secondReviewer) {
        this.secondReviewer = secondReviewer;
    }

    public LocalDateTime getSecondReviewedAt() {
        return secondReviewedAt;
    }

    public void setSecondReviewedAt(LocalDateTime secondReviewedAt) {
        this.secondReviewedAt = secondReviewedAt;
    }

    public String getSecondComment() {
        return secondComment;
    }

    public void setSecondComment(String secondComment) {
        this.secondComment = secondComment;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public List<ApplicationAttachment> getAttachments() {
        return attachments;
    }

    public void setAttachments(List<ApplicationAttachment> attachments) {
        this.attachments = attachments;
    }

    public List<ReviewHistory> getHistories() {
        return histories;
    }

    public void setHistories(List<ReviewHistory> histories) {
        this.histories = histories;
    }
}
