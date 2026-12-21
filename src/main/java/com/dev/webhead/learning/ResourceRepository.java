package com.dev.webhead.learning;

import com.dev.webhead.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ResourceRepository extends JpaRepository<LearningResource, UUID> {
    List<LearningResource> findByModule(LearningModule module);
    List<LearningResource> findByModuleAndStatusOrderByCreatedAtDesc(LearningModule module, String status);
    List<LearningResource> findByModuleAndResourceTypeAndStatusOrderByCreatedAtDesc(
            LearningModule module, String resourceType, String status);
    List<LearningResource> findByStatusOrderByCreatedAtDesc(String status);
    long countByModuleAndStatus(LearningModule module, String status);
    long countByModuleAndResourceTypeAndStatus(LearningModule module, String resourceType, String status);
    long countByCreator(User creator);
}
