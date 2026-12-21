package com.dev.webhead.community;

import com.dev.webhead.learning.LearningResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContentReportRepository extends JpaRepository<ContentReport, UUID> {
    List<ContentReport> findByResourceInOrderByCreatedAtDesc(List<LearningResource> resources);
    List<ContentReport> findByResource_Module_CommunityAndStatusOrderByCreatedAtDesc(
            Community community, String status);
    boolean existsByResourceAndReporterAndStatus(LearningResource resource, com.dev.webhead.user.User reporter, String status);
}
