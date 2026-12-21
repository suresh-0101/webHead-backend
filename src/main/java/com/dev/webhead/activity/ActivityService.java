package com.dev.webhead.activity;

import com.dev.webhead.activity.ActivityDtos.*;
import com.dev.webhead.community.*;
import com.dev.webhead.learning.*;
import com.dev.webhead.user.User;
import com.dev.webhead.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class ActivityService {
    private final ActivityEventRepository events;
    private final NotificationRepository notifications;
    private final CommunityRepository communities;
    private final CommunityMemberRepository memberships;
    private final UserRepository users;
    private final ResourceRepository resources;
    private final ResourceVoteRepository votes;
    private final CommentRepository comments;

    public ActivityService(ActivityEventRepository events, NotificationRepository notifications,
                           CommunityRepository communities, CommunityMemberRepository memberships,
                           UserRepository users, ResourceRepository resources,
                           ResourceVoteRepository votes, CommentRepository comments) {
        this.events = events;
        this.notifications = notifications;
        this.communities = communities;
        this.memberships = memberships;
        this.users = users;
        this.resources = resources;
        this.votes = votes;
        this.comments = comments;
    }

    @Transactional
    public void record(Community community, User actor, String type, String entityType, UUID entityId) {
        events.save(new ActivityEvent(community, actor, type, entityType, entityId));
    }

    @Transactional
    public void notify(User recipient, User actor, String type, UUID referenceId) {
        if (recipient != null && (actor == null || !recipient.getId().equals(actor.getId()))) {
            notifications.save(new Notification(recipient, actor, type, referenceId));
        }
    }

    @Transactional
    public void notifyCommunityModerators(Community community, User actor, String type, UUID referenceId) {
        memberships.findByCommunityAndRoleIn(community, List.of("OWNER", "MODERATOR")).stream()
                .map(CommunityMember::getUser)
                .filter(recipient -> !recipient.getId().equals(actor.getId()))
                .forEach(recipient -> notifications.save(new Notification(recipient, actor, type, referenceId)));
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> communityActivity(String slug, String userId) {
        Community community = community(slug);
        User user = user(userId);
        requireMember(community, user);
        return events.findTop50ByCommunityOrderByCreatedAtDesc(community).stream()
                .map(this::activityResponse).toList();
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(String userId) {
        User user = user(userId);
        List<Community> joined = memberships.findByUserOrderByJoinedAtDesc(user).stream()
                .map(CommunityMember::getCommunity).toList();
        Set<UUID> joinedIds = new HashSet<>();
        joined.forEach(community -> joinedIds.add(community.getId()));

        List<ActivityResponse> recentActivity = joined.isEmpty() ? List.of()
                : events.findTop100ByCommunityInOrderByCreatedAtDesc(joined).stream()
                .limit(12).map(this::activityResponse).toList();

        List<LearningResource> visibleResources = resources.findByStatusOrderByCreatedAtDesc("PUBLISHED").stream()
                .filter(resource -> joinedIds.contains(resource.getModule().getCommunity().getId()))
                .toList();
        List<FeedResource> recentResources = visibleResources.stream().limit(8)
                .map(resource -> feedResource(resource, score(resource))).toList();

        List<FeedResource> popularResources = visibleResources.stream()
                .map(resource -> feedResource(resource, score(resource)))
                .sorted(Comparator.comparingLong(FeedResource::score).reversed())
                .limit(8).toList();

        List<com.dev.webhead.community.CommunityDtos.CommunityResponse> recommended =
                communities.findByVisibilityOrderByCreatedAtDesc("PUBLIC").stream()
                        .filter(community -> !joinedIds.contains(community.getId()))
                        .limit(6)
                        .map(community -> new com.dev.webhead.community.CommunityDtos.CommunityResponse(
                                community.getId().toString(), community.getName(), community.getSlug(),
                                community.getDescription(), community.getImageUrl(), community.getVisibility(),
                                community.getOwner().getFullName(), community.getOwner().getUsername(),
                                memberships.countByCommunity(community), null, community.getCreatedAt().toString()))
                        .toList();

        return new DashboardResponse(recentActivity, recentResources, popularResources, recommended);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> myNotifications(String userId, boolean unreadOnly) {
        User user = user(userId);
        List<Notification> result = unreadOnly
                ? notifications.findTop100ByUserAndReadFalseOrderByCreatedAtDesc(user)
                : notifications.findTop100ByUserOrderByCreatedAtDesc(user);
        return result.stream().map(this::notificationResponse).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(String userId) {
        return notifications.countByUserAndReadFalse(user(userId));
    }

    @Transactional
    public void markNotificationRead(String id, String userId) {
        User user = user(userId);
        Notification notification = notifications.findById(uuid(id))
                .filter(item -> item.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.markRead();
    }

    @Transactional
    public int markAllNotificationsRead(String userId) {
        return notifications.markAllRead(user(userId));
    }

    private ActivityResponse activityResponse(ActivityEvent event) {
        return new ActivityResponse(event.getId().toString(), event.getCommunity().getSlug(),
                event.getCommunity().getName(), event.getActor().getUsername(), event.getEventType(),
                event.getEntityType(), event.getEntityId().toString(), event.getCreatedAt().toString());
    }

    private NotificationResponse notificationResponse(Notification notification) {
        return new NotificationResponse(notification.getId().toString(),
                notification.getActor() == null ? null : notification.getActor().getUsername(),
                notification.getType(), notification.getReferenceId() == null ? null : notification.getReferenceId().toString(),
                notification.isRead(), notification.getCreatedAt().toString());
    }

    private FeedResource feedResource(LearningResource resource, long score) {
        Community community = resource.getModule().getCommunity();
        return new FeedResource(resource.getId().toString(), resource.getTitle(), community.getSlug(),
                community.getName(), resource.getResourceType(), resource.getResourceUrl(),
                resource.getCreatedAt().toString(), score);
    }

    private long score(LearningResource resource) {
        return votes.countByResourceAndVoteType(resource, (short) 1) -
                votes.countByResourceAndVoteType(resource, (short) -1);
    }

    private Community community(String slug) {
        return communities.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
    }

    private User user(String id) {
        return users.findById(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private void requireMember(Community community, User user) {
        if (memberships.findByCommunityAndUser(community, user).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Community membership required");
        }
    }

    private UUID uuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid identifier");
        }
    }
}
