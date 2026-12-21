package com.dev.webhead.community;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;

public final class CommunityManagementDtos {
    private CommunityManagementDtos() {}

    public record MemberResponse(String userId, String username, String fullName, String role, String joinedAt) {}

    public record RoleRequest(@NotBlank @Pattern(regexp = "MEMBER|MODERATOR") String role) {}

    public record JoinRequestResponse(String id, String communitySlug, String userId,
                                      String username, String fullName, String status, String createdAt) {}

    public record ReviewJoinRequest(@NotBlank @Pattern(regexp = "APPROVE|REJECT") String action) {}

    public record CreateInvitationRequest(@Email @Size(max = 255) String inviteeEmail,
                                          @Min(1) @Max(365) Integer expiresInDays,
                                          @Min(1) @Max(1000) Integer maxUses) {}

    public record InvitationResponse(String id, String token, String communitySlug, String expiresAt, Integer maxUses) {}

    public record InvitationMetadata(String id, String communitySlug, String expiresAt,
                                    Integer maxUses, int usageCount, boolean active) {}

    public record JoinResponse(String status, String communitySlug, String message) {}

    public record ProfileUpdateRequest(@Size(min = 3, max = 50) String username,
                                       @Size(max = 255) String fullName,
                                       @Size(max = 2048) String profileImage,
                                       @Size(max = 5000) String bio) {}
}
