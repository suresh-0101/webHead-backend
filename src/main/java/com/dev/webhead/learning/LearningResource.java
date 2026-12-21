package com.dev.webhead.learning;

import com.dev.webhead.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resources")
public class LearningResource {
    @Id
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id", nullable = false)
    private LearningModule module;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User creator;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "resource_type", nullable = false, length = 30)
    private String resourceType;

    @Column(name = "resource_url", columnDefinition = "TEXT")
    private String resourceUrl;

    @Column(name = "file_key")
    private String fileKey;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LearningResource() {}

    public LearningResource(LearningModule module, User creator, String title, String description,
                            String resourceType, String resourceUrl, String fileKey) {
        this.id = UUID.randomUUID();
        this.module = module;
        this.creator = creator;
        this.title = title;
        this.description = description;
        this.resourceType = resourceType;
        this.resourceUrl = resourceUrl;
        this.fileKey = fileKey;
        this.status = "PUBLISHED";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public LearningModule getModule() { return module; }
    public User getCreator() { return creator; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getResourceType() { return resourceType; }
    public String getResourceUrl() { return resourceUrl; }
    public String getFileKey() { return fileKey; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void update(String title, String description, String resourceUrl) {
        this.title = title;
        this.description = description;
        if (!"PDF".equals(resourceType)) this.resourceUrl = resourceUrl;
        this.updatedAt = Instant.now();
    }

    public void setStatus(String status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }
}
