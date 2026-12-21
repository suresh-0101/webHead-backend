package com.dev.webhead.community;

import com.dev.webhead.community.CommunityManagementDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class CommunityManagementController {
    private final CommunityManagementService management;

    public CommunityManagementController(CommunityManagementService management) {
        this.management = management;
    }

    @GetMapping("/api/communities/{slug}/members")
    public List<MemberResponse> members(@PathVariable String slug,
                                        @AuthenticationPrincipal String userId) {
        return management.members(slug, userId);
    }

    @PatchMapping("/api/communities/{slug}/members/{targetUserId}")
    public MemberResponse updateRole(@PathVariable String slug, @PathVariable String targetUserId,
                                     @Valid @RequestBody RoleRequest request,
                                     @AuthenticationPrincipal String userId) {
        return management.updateRole(slug, targetUserId, request, userId);
    }

    @DeleteMapping("/api/communities/{slug}/members/{targetUserId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable String slug, @PathVariable String targetUserId,
                             @AuthenticationPrincipal String userId) {
        management.removeMember(slug, targetUserId, userId);
    }

    @PostMapping("/api/communities/{slug}/join-request")
    public JoinResponse requestJoin(@PathVariable String slug,
                                    @AuthenticationPrincipal String userId) {
        return management.requestJoin(slug, userId);
    }

    @GetMapping("/api/communities/{slug}/join-requests")
    public List<JoinRequestResponse> pendingRequests(@PathVariable String slug,
                                                     @AuthenticationPrincipal String userId) {
        return management.pendingRequests(slug, userId);
    }

    @PatchMapping("/api/join-requests/{id}")
    public JoinRequestResponse reviewJoinRequest(@PathVariable String id,
                                                 @Valid @RequestBody ReviewJoinRequest request,
                                                 @AuthenticationPrincipal String userId) {
        return management.reviewRequest(id, request, userId);
    }

    @PostMapping("/api/communities/{slug}/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public InvitationResponse createInvitation(@PathVariable String slug,
                                               @Valid @RequestBody CreateInvitationRequest request,
                                               @AuthenticationPrincipal String userId) {
        return management.createInvitation(slug, request, userId);
    }

    @GetMapping("/api/communities/{slug}/invitations")
    public List<InvitationMetadata> invitations(@PathVariable String slug,
                                                @AuthenticationPrincipal String userId) {
        return management.invitations(slug, userId);
    }

    @DeleteMapping("/api/invitations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeInvitation(@PathVariable String id, @AuthenticationPrincipal String userId) {
        management.revokeInvitation(id, userId);
    }

    @PostMapping("/api/invitations/{token}/accept")
    public JoinResponse acceptInvitation(@PathVariable String token,
                                         @AuthenticationPrincipal String userId) {
        return management.acceptInvitation(token, userId);
    }

    @PostMapping("/api/invitations/{id}/accept-targeted")
    public JoinResponse acceptTargetedInvitation(@PathVariable String id,
                                                 @AuthenticationPrincipal String userId) {
        return management.acceptTargetedInvitation(id, userId);
    }
}
