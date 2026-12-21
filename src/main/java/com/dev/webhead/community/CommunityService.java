package com.dev.webhead.community;

import com.dev.webhead.activity.ActivityService;
import com.dev.webhead.learning.ResourceCleanupService;
import com.dev.webhead.community.CommunityDtos.*;
import com.dev.webhead.user.User;
import com.dev.webhead.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CommunityService {
    private static final Logger log = LoggerFactory.getLogger(CommunityService.class);

    private final CommunityRepository communities;
    private final CommunityMemberRepository members;
    private final UserRepository users;
    private final ActivityService activity;
    private final ResourceCleanupService resourceCleanup;

    public CommunityService(CommunityRepository communities,
                            CommunityMemberRepository members,
                            UserRepository users,
                            ActivityService activity,
                            ResourceCleanupService resourceCleanup) {
        this.communities = communities;
        this.members = members;
        this.users = users;
        this.activity = activity;
        this.resourceCleanup = resourceCleanup;
    }

    @Transactional
    public CommunityResponse create(CreateCommunityRequest request, String userId) {
        User owner = getUser(userId);
        String slug = uniqueSlug(request.name());
        Community community = new Community(request.name().trim(), slug,
                request.description() == null ? null : request.description().trim(),
                request.imageUrl() == null || request.imageUrl().isBlank() ? null : request.imageUrl().trim(),
                request.visibility(), owner);
        communities.save(community);
        members.save(new CommunityMember(community, owner, "OWNER"));
        activity.record(community, owner, "COMMUNITY_CREATED", "COMMUNITY", community.getId());
        return toResponse(community, owner, "OWNER");
    }

    @Transactional
    public CommunityResponse update(String slug, UpdateCommunityRequest request, String userId) {
        Community community = getOwnedCommunity(slug, userId);
        String updatedName = request.name().trim();
        String updatedSlug = uniqueSlugForUpdate(updatedName, community.getId());
        String imageUrl = request.imageUrl() == null || request.imageUrl().isBlank()
                ? null : request.imageUrl().trim();
        community.update(updatedName, updatedSlug,
                request.description() == null ? null : request.description().trim(),
                imageUrl, request.visibility());
        log.info("Community updated id={} ownerId={}", community.getId(), userId);
        return toResponse(community, getUser(userId), "OWNER");
    }

    @Transactional
    public void delete(String slug, String userId) {
        Community community = getOwnedCommunity(slug, userId);
        resourceCleanup.deleteCommunityFiles(community);
        members.deleteAllByCommunity(community);
        communities.delete(community);
        log.info("Community deleted id={} ownerId={}", community.getId(), userId);
    }

    @Transactional(readOnly = true)
    public List<CommunityResponse> browse(String search, String userId) {
        User viewer = getOptionalUser(userId);
        List<Community> found = search == null || search.isBlank()
                ? communities.findByVisibilityOrderByCreatedAtDesc("PUBLIC")
                : communities.findByVisibilityAndNameContainingIgnoreCaseOrderByCreatedAtDesc("PUBLIC", search.trim());
        return found.stream().map(community -> toResponse(community, viewer)).toList();
    }

    @Transactional(readOnly = true)
    public List<CommunityResponse> myCommunities(String userId) {
        User user = getUser(userId);
        return members.findByUserOrderByJoinedAtDesc(user).stream()
                .map(member -> toResponse(member.getCommunity(), user, member.getRole()))
                .toList();
    }

    @Transactional(readOnly = true)
    public CommunityResponse getBySlug(String slug, String userId) {
        Community community = communities.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
        User viewer = getOptionalUser(userId);

        String role = viewer == null ? null : members.findByCommunityAndUser(community, viewer)
                .map(CommunityMember::getRole).orElse(null);
        if ("PRIVATE".equals(community.getVisibility()) && role == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found");
        }
        return toResponse(community, viewer, role);
    }

    @Transactional
    public CommunityResponse join(String slug, String userId) {
        Community community = communities.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
        if (!"PUBLIC".equals(community.getVisibility())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This community requires membership approval");
        }
        User user = getUser(userId);
        var existing = members.findByCommunityAndUser(community, user);
        if (existing.isPresent()) {
            return toResponse(community, user, existing.get().getRole());
        }
        members.save(new CommunityMember(community, user, "MEMBER"));
        activity.record(community, user, "MEMBER_JOINED", "USER", user.getId());
        return toResponse(community, user, "MEMBER");
    }

    @Transactional
    public void leave(String slug, String userId) {
        Community community = communities.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
        User user = getUser(userId);
        CommunityMember membership = members.findByCommunityAndUser(community, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "You are not a member"));
        if ("OWNER".equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The owner cannot leave the community");
        }
        members.deleteByCommunityAndUser(community, user);
    }

    private User getUser(String userId) {
        return users.findById(UUID.fromString(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private Community getOwnedCommunity(String slug, String userId) {
        Community community = communities.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
        User user = getUser(userId);
        boolean isOwner = members.findByCommunityAndUser(community, user)
                .map(member -> "OWNER".equals(member.getRole()))
                .orElse(false);
        if (!isOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the community owner can do this");
        }
        return community;
    }

    private User getOptionalUser(String userId) {
        if (userId == null || userId.isBlank()) return null;
        return users.findById(UUID.fromString(userId)).orElse(null);
    }

    private CommunityResponse toResponse(Community community, User viewer) {
        String role = viewer == null ? null : members.findByCommunityAndUser(community, viewer)
                .map(CommunityMember::getRole).orElse(null);
        return toResponse(community, viewer, role);
    }

    private CommunityResponse toResponse(Community community, User unusedViewer, String role) {
        long memberCount = members.countByCommunity(community);
        return new CommunityResponse(community.getId().toString(), community.getName(), community.getSlug(),
                community.getDescription(), community.getImageUrl(), community.getVisibility(),
                community.getOwner().getFullName(), community.getOwner().getUsername(),
                memberCount, role, community.getCreatedAt().toString());
    }

    private String uniqueSlug(String name) {
        String base = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (base.isBlank()) base = "community";
        String candidate = base;
        int suffix = 1;
        while (communities.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private String uniqueSlugForUpdate(String name, UUID communityId) {
        String base = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (base.isBlank()) base = "community";
        String candidate = base;
        int suffix = 1;
        while (communities.existsBySlugAndIdNot(candidate, communityId)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }
}
