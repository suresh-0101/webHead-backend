package com.dev.webhead.activity;

import com.dev.webhead.community.Community;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ActivityEventRepository extends JpaRepository<ActivityEvent, UUID> {
    List<ActivityEvent> findTop50ByCommunityOrderByCreatedAtDesc(Community community);
    List<ActivityEvent> findTop100ByCommunityInOrderByCreatedAtDesc(List<Community> communities);
}
