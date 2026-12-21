package com.dev.webhead.community;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class CommunityDtos {
    private CommunityDtos() {}

    public record CreateCommunityRequest(
            @NotBlank @Size(min = 3, max = 100) String name,
            @Size(max = 5000) String description,
            @Size(max = 2048) String imageUrl,
            @NotBlank @Pattern(regexp = "PUBLIC|PRIVATE") String visibility) {}

    public record UpdateCommunityRequest(
            @NotBlank @Size(min = 3, max = 100) String name,
            @Size(max = 5000) String description,
            @Size(max = 2048) String imageUrl,
            @NotBlank @Pattern(regexp = "PUBLIC|PRIVATE") String visibility) {}

    public record CommunityResponse(
            String id,
            String name,
            String slug,
            String description,
            String imageUrl,
            String visibility,
            String ownerName,
            String ownerUsername,
            long memberCount,
            String myRole,
            String createdAt) {}
}
