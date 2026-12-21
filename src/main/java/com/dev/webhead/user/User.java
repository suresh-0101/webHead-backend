package com.dev.webhead.user;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "full_name")
    private String fullName;

    @Column(name = "profile_image")
    private String profileImage;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {}

    public User(String username, String email, String passwordHash, String fullName) {
        this.id = UUID.randomUUID();
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public String getProfileImage() { return profileImage; }
    public String getBio() { return bio; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateProfile(String username, String email, String fullName, String profileImage, String bio) {
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.profileImage = profileImage;
        this.bio = bio;
        this.updatedAt = Instant.now();
    }

    public void setProfileImage(String profileImage) { this.profileImage = profileImage; this.updatedAt = Instant.now(); }
}
