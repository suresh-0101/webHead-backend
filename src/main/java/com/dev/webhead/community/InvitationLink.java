package com.dev.webhead.community;

import com.dev.webhead.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "invitation_links")
public class InvitationLink {
    @Id
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "community_id", nullable = false)
    private Community community;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User creator;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_user_id")
    private User invitedUser;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "max_uses")
    private Integer maxUses;

    @Column(name = "usage_count", nullable = false)
    private int usageCount;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected InvitationLink() {}

    public InvitationLink(Community community, String tokenHash, User creator, User invitedUser,
                          Instant expiresAt, Integer maxUses) {
        this.id = UUID.randomUUID();
        this.community = community;
        this.tokenHash = tokenHash;
        this.creator = creator;
        this.invitedUser = invitedUser;
        this.expiresAt = expiresAt;
        this.maxUses = maxUses;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Community getCommunity() { return community; }
    public Instant getExpiresAt() { return expiresAt; }
    public User getInvitedUser() { return invitedUser; }
    public Integer getMaxUses() { return maxUses; }
    public int getUsageCount() { return usageCount; }
    public boolean isActive() { return active; }
    public boolean isUsableAt(Instant now) {
        return active && (expiresAt == null || expiresAt.isAfter(now)) &&
                (maxUses == null || usageCount < maxUses);
    }
    public void deactivate() { this.active = false; }
    public void use() {
        usageCount++;
        if (maxUses != null && usageCount >= maxUses) active = false;
    }
}
