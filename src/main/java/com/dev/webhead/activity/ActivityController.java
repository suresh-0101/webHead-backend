package com.dev.webhead.activity;

import com.dev.webhead.activity.ActivityDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ActivityController {
    private final ActivityService activity;

    public ActivityController(ActivityService activity) {
        this.activity = activity;
    }

    @GetMapping("/api/dashboard")
    public DashboardResponse dashboard(@AuthenticationPrincipal String userId) {
        return activity.dashboard(userId);
    }

    @GetMapping("/api/communities/{slug}/activity")
    public List<ActivityResponse> communityActivity(@PathVariable String slug,
                                                    @AuthenticationPrincipal String userId) {
        return activity.communityActivity(slug, userId);
    }

    @GetMapping("/api/users/me/notifications")
    public List<NotificationResponse> notifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @AuthenticationPrincipal String userId) {
        return activity.myNotifications(userId, unreadOnly);
    }

    @GetMapping("/api/users/me/notifications/unread-count")
    public long unreadCount(@AuthenticationPrincipal String userId) {
        return activity.unreadCount(userId);
    }

    @PatchMapping("/api/users/me/notifications/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable String id, @AuthenticationPrincipal String userId) {
        activity.markNotificationRead(id, userId);
    }

    @PatchMapping("/api/users/me/notifications/read-all")
    public int markAllRead(@AuthenticationPrincipal String userId) {
        return activity.markAllNotificationsRead(userId);
    }
}
