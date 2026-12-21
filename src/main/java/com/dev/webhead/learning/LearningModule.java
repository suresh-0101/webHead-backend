package com.dev.webhead.learning;

import com.dev.webhead.community.Community;
import com.dev.webhead.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "modules", uniqueConstraints = @UniqueConstraint(columnNames = {"community_id", "position"}))
public class LearningModule {
    @Id
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "community_id", nullable = false)
    private Community community;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User creator;

    @Column(nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected LearningModule() {}

    public LearningModule(Community community, String title, String description, User creator, int position) {
        this.id = UUID.randomUUID();
        this.community = community;
        this.title = title;
        this.description = description;
        this.creator = creator;
        this.position = position;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Community getCommunity() { return community; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public User getCreator() { return creator; }
    public int getPosition() { return position; }
    public Instant getCreatedAt() { return createdAt; }

    public void update(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public void setPosition(int position) { this.position = position; }
}
