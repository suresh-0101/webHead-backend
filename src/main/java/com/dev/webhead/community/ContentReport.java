package com.dev.webhead.community;

import com.dev.webhead.learning.LearningResource;
import com.dev.webhead.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "content_reports")
public class ContentReport {
    @Id
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "resource_id", nullable = false)
    private LearningResource resource;

    @Column(nullable = false, length = 100)
    private String reason;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewer;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected ContentReport() {}

    public ContentReport(User reporter, LearningResource resource, String reason, String description) {
        this.id = UUID.randomUUID();
        this.reporter = reporter;
        this.resource = resource;
        this.reason = reason;
        this.description = description;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public LearningResource getResource() { return resource; }
    public User getReporter() { return reporter; }
    public String getReason() { return reason; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public User getReviewer() { return reviewer; }
    public void review(String status, User reviewer) {
        this.status = status;
        this.reviewer = reviewer;
        this.reviewedAt = Instant.now();
    }
}
