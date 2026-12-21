package com.dev.webhead.community;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommunityRepository extends JpaRepository<Community, UUID> {
    Optional<Community> findBySlug(String slug);
    boolean existsBySlug(String slug);
    List<Community> findByVisibilityOrderByCreatedAtDesc(String visibility);
    List<Community> findByVisibilityAndNameContainingIgnoreCaseOrderByCreatedAtDesc(String visibility, String name);
    boolean existsBySlugAndIdNot(String slug, UUID id);
}
