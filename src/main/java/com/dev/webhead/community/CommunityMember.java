package com.dev.webhead.community;

import com.dev.webhead.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "community_members", uniqueConstraints = @UniqueConstraint(columnNames = {"community_id", "user_id"}))
public class CommunityMember {
    @Id
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "community_id", nullable = false)
    private Community community;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 20)
    private String role;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    protected CommunityMember() {}

    public CommunityMember(Community community, User user, String role) {
        this.id = UUID.randomUUID();
        this.community = community;
        this.user = user;
        this.role = role;
        this.joinedAt = Instant.now();
    }

    public Community getCommunity() { return community; }
    public String getRole() { return role; }
    public User getUser() { return user; }
    public Instant getJoinedAt() { return joinedAt; }
    public void setRole(String role) { this.role = role; }
}
