package com.dev.webhead.activity;

import java.util.List;

public final class ActivityDtos {
    private ActivityDtos() {}

    public record ActivityResponse(String id, String communitySlug, String communityName,
                                   String actorUsername, String eventType, String entityType,
                                   String entityId, String createdAt) {}

    public record NotificationResponse(String id, String actorUsername, String type,
                                       String referenceId, boolean read, String createdAt) {}

    public record FeedResource(String id, String title, String communitySlug, String communityName,
                               String resourceType, String resourceUrl, String createdAt, long score) {}

    public record DashboardResponse(List<ActivityResponse> recentActivity,
                                    List<FeedResource> recentResources,
                                    List<FeedResource> popularResources,
                                    List<com.dev.webhead.community.CommunityDtos.CommunityResponse> recommendedCommunities) {}
}
