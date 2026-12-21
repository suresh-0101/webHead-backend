package com.dev.webhead.community;

import com.dev.webhead.activity.ActivityService;
import com.dev.webhead.community.CommunityManagementDtos.*;
import com.dev.webhead.user.User;
import com.dev.webhead.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CommunityManagementService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CommunityRepository communities;
    private final CommunityMemberRepository memberships;
    private final JoinRequestRepository joinRequests;
    private final InvitationLinkRepository invitations;
    private final UserRepository users;
    private final ActivityService activity;

    public CommunityManagementService(CommunityRepository communities, CommunityMemberRepository memberships,
                                     JoinRequestRepository joinRequests, InvitationLinkRepository invitations,
                                     UserRepository users, ActivityService activity) {
        this.communities = communities;
        this.memberships = memberships;
        this.joinRequests = joinRequests;
        this.invitations = invitations;
        this.users = users;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> members(String slug, String userId) {
        Community community = community(slug);
        User actor = user(userId);
        requireMember(community, actor);
        return memberships.findByCommunityOrderByJoinedAtAsc(community).stream()
                .map(member -> new MemberResponse(member.getUser().getId().toString(),
                        member.getUser().getUsername(), member.getUser().getFullName(),
                        member.getRole(), member.getJoinedAt().toString()))
                .toList();
    }

    @Transactional
    public JoinResponse requestJoin(String slug, String userId) {
        Community community = community(slug);
        if (!"PRIVATE".equals(community.getVisibility())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Public communities can be joined directly");
        }
        User actor = user(userId);
        if (memberships.findByCommunityAndUser(community, actor).isPresent()) {
            return new JoinResponse("MEMBER", slug, "You are already a member");
        }
        Optional<JoinRequest> existing = joinRequests.findByCommunityAndUser(community, actor);
        JoinRequest request;
        if (existing.isPresent()) {
            request = existing.get();
            if ("PENDING".equals(request.getStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A join request is already pending");
            }
            request.resubmit();
        } else {
            request = new JoinRequest(community, actor);
        }
        joinRequests.save(request);
        activity.notifyCommunityModerators(community, actor, "JOIN_REQUEST", request.getId());
        return new JoinResponse("PENDING", slug, "Your request was sent for review");
    }

    @Transactional(readOnly = true)
    public List<JoinRequestResponse> pendingRequests(String slug, String userId) {
        Community community = community(slug);
        requireModerator(community, user(userId));
        return joinRequests.findByCommunityAndStatusOrderByCreatedAtAsc(community, "PENDING").stream()
                .map(this::joinRequestResponse).toList();
    }

    @Transactional
    public JoinRequestResponse reviewRequest(String id, ReviewJoinRequest request, String userId) {
        JoinRequest joinRequest = joinRequests.findByIdForUpdate(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Join request not found"));
        User actor = user(userId);
        requireModerator(joinRequest.getCommunity(), actor);
        if (!"PENDING".equals(joinRequest.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Join request has already been reviewed");
        }

        String decision = request.action();
        if ("APPROVE".equals(decision)) {
            memberships.findByCommunityAndUser(joinRequest.getCommunity(), joinRequest.getUser())
                    .orElseGet(() -> memberships.save(new CommunityMember(
                            joinRequest.getCommunity(), joinRequest.getUser(), "MEMBER")));
            joinRequest.review("APPROVED", actor);
            activity.record(joinRequest.getCommunity(), actor, "MEMBER_JOINED", "USER", joinRequest.getUser().getId());
        } else {
            joinRequest.review("REJECTED", actor);
        }
        activity.notify(joinRequest.getUser(), actor, "JOIN_REQUEST_" + decision, joinRequest.getCommunity().getId());
        return joinRequestResponse(joinRequest);
    }

    @Transactional
    public MemberResponse updateRole(String slug, String targetUserId, RoleRequest request, String userId) {
        Community community = community(slug);
        User actor = user(userId);
        if (!"OWNER".equals(requireMember(community, actor).getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can manage moderator roles");
        }
        User target = user(targetUserId);
        CommunityMember membership = memberships.findByCommunityAndUser(community, target)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community member not found"));
        if ("OWNER".equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The owner role cannot be changed here");
        }
        membership.setRole(request.role());
        return memberResponse(membership);
    }

    @Transactional
    public void removeMember(String slug, String targetUserId, String userId) {
        Community community = community(slug);
        User actor = user(userId);
        CommunityMember actorMembership = requireMember(community, actor);
        User target = user(targetUserId);
        CommunityMember targetMembership = memberships.findByCommunityAndUser(community, target)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community member not found"));

        boolean owner = "OWNER".equals(actorMembership.getRole());
        boolean moderator = "MODERATOR".equals(actorMembership.getRole());
        if (!owner && !moderator && !actor.getId().equals(target.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only moderators can remove other members");
        }
        if ("OWNER".equals(targetMembership.getRole())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The owner cannot be removed");
        }
        if (moderator && "MODERATOR".equals(targetMembership.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Moderators cannot remove other moderators");
        }
        memberships.deleteByCommunityAndUser(community, target);
        activity.notify(target, actor, "REMOVED_FROM_COMMUNITY", community.getId());
    }

    @Transactional
    public InvitationResponse createInvitation(String slug, CreateInvitationRequest request, String userId) {
        Community community = community(slug);
        User actor = user(userId);
        requireModerator(community, actor);
        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        Instant expiresAt = request.expiresInDays() == null ? null
                : Instant.now().plusSeconds(request.expiresInDays() * 24L * 60L * 60L);
        User invitee = request.inviteeEmail() == null || request.inviteeEmail().isBlank() ? null
                : users.findByEmailIgnoreCase(request.inviteeEmail().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No account uses that email"));
        InvitationLink invitation = invitations.save(new InvitationLink(
                community, hash(rawToken), actor, invitee, expiresAt, request.maxUses()));
        activity.notify(invitee, actor, "COMMUNITY_INVITATION", invitation.getId());
        return new InvitationResponse(invitation.getId().toString(), rawToken, community.getSlug(),
                expiresAt == null ? null : expiresAt.toString(), request.maxUses());
    }

    @Transactional(readOnly = true)
    public List<InvitationMetadata> invitations(String slug, String userId) {
        Community community = community(slug);
        requireModerator(community, user(userId));
        return invitations.findByCommunityOrderByCreatedAtDesc(community).stream()
                .map(invitation -> new InvitationMetadata(invitation.getId().toString(), slug,
                        invitation.getExpiresAt() == null ? null : invitation.getExpiresAt().toString(),
                        invitation.getMaxUses(), invitation.getUsageCount(), invitation.isActive()))
                .toList();
    }

    @Transactional
    public void revokeInvitation(String id, String userId) {
        InvitationLink invitation = invitations.findByIdForUpdate(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        requireModerator(invitation.getCommunity(), user(userId));
        invitation.deactivate();
    }

    @Transactional
    public JoinResponse acceptInvitation(String rawToken, String userId) {
        InvitationLink invitation = invitations.findByTokenHashForUpdate(hash(rawToken))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        User user = user(userId);
        if (invitation.getInvitedUser() != null &&
                !invitation.getInvitedUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This invitation was issued to another account");
        }
        return acceptInvitation(invitation, user);
    }

    @Transactional
    public JoinResponse acceptTargetedInvitation(String invitationId, String userId) {
        InvitationLink invitation = invitations.findByIdForUpdate(uuid(invitationId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        User user = user(userId);
        if (invitation.getInvitedUser() == null ||
                !invitation.getInvitedUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This invitation is not assigned to this account");
        }
        return acceptInvitation(invitation, user);
    }

    private JoinResponse acceptInvitation(InvitationLink invitation, User user) {
        if (!invitation.isUsableAt(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Invitation is expired or has no remaining uses");
        }
        var existing = memberships.findByCommunityAndUser(invitation.getCommunity(), user);
        if (existing.isEmpty()) {
            memberships.save(new CommunityMember(invitation.getCommunity(), user, "MEMBER"));
            activity.record(invitation.getCommunity(), user, "MEMBER_JOINED", "USER", user.getId());
        }
        invitation.use();
        return new JoinResponse("MEMBER", invitation.getCommunity().getSlug(), "You joined the community");
    }

    private JoinRequestResponse joinRequestResponse(JoinRequest request) {
        return new JoinRequestResponse(request.getId().toString(), request.getCommunity().getSlug(),
                request.getUser().getId().toString(), request.getUser().getUsername(),
                request.getUser().getFullName(), request.getStatus(), request.getCreatedAt().toString());
    }

    private MemberResponse memberResponse(CommunityMember membership) {
        User user = membership.getUser();
        return new MemberResponse(user.getId().toString(), user.getUsername(), user.getFullName(),
                membership.getRole(), membership.getJoinedAt().toString());
    }

    private Community community(String slug) {
        return communities.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
    }

    private User user(String id) {
        return users.findById(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private CommunityMember requireMember(Community community, User user) {
        return memberships.findByCommunityAndUser(community, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Community membership required"));
    }

    private CommunityMember requireModerator(Community community, User user) {
        CommunityMember membership = requireMember(community, user);
        if (!"OWNER".equals(membership.getRole()) && !"MODERATOR".equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Owner or moderator permission required");
        }
        return membership;
    }

    private UUID uuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid identifier");
        }
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
