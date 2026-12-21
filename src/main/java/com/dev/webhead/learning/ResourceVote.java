package com.dev.webhead.learning;

import com.dev.webhead.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resource_votes", uniqueConstraints = @UniqueConstraint(columnNames = {"resource_id", "user_id"}))
public class ResourceVote {
    @Id
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "resource_id", nullable = false)
    private LearningResource resource;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "vote_type", nullable = false)
    private short voteType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ResourceVote() {}

    public ResourceVote(LearningResource resource, User user, short voteType) {
        this.id = UUID.randomUUID();
        this.resource = resource;
        this.user = user;
        this.voteType = voteType;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public short getVoteType() { return voteType; }
    public void change(short voteType) { this.voteType = voteType; this.updatedAt = Instant.now(); }
}
