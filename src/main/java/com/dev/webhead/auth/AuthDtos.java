package com.dev.webhead.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @Size(max = 255) String fullName) {}

    public record LoginRequest(@NotBlank @Email String email,
                               @NotBlank String password) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record LogoutRequest(@NotBlank String refreshToken) {}

    public record ProfileUpdateRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Email @Size(max = 255) String email,
            @Size(max = 255) String fullName,
            @Size(max = 2048) String profileImage,
            @Size(max = 5000) String bio) {}

    public record AuthResponse(String accessToken, String refreshToken, UserResponse user) {}

    public record UserResponse(String id, String username, String email, String fullName,
                               String profileImage, String bio, String createdAt) {}

    public record ContributionResponse(long modules, long resources, long comments) {}
}
