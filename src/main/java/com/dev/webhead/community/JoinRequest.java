package com.dev.webhead.community;

import com.dev.webhead.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "join_requests", uniqueConstraints = @UniqueConstraint(columnNames = {"community_id", "user_id"}))
public class JoinRequest {
    @Id
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "community_id", nullable = false)
    private Community community;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 20)
    private String status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewer;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected JoinRequest() {}

    public JoinRequest(Community community, User user) {
        this.id = UUID.randomUUID();
        this.community = community;
        this.user = user;
        this.status = "PENDING";
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Community getCommunity() { return community; }
    public User getUser() { return user; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void review(String status, User reviewer) {
        this.status = status;
        this.reviewer = reviewer;
        this.reviewedAt = Instant.now();
    }
    public void resubmit() {
        this.status = "PENDING";
        this.reviewer = null;
        this.reviewedAt = null;
        this.createdAt = Instant.now();
    }
}
