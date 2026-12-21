package com.dev.webhead.learning;

import com.dev.webhead.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommentRepository extends JpaRepository<ResourceComment, UUID> {
    List<ResourceComment> findByResourceAndParentIsNullOrderByCreatedAtAsc(LearningResource resource);
    List<ResourceComment> findByParentOrderByCreatedAtAsc(ResourceComment parent);
    long countByResource(LearningResource resource);
    long countByParent(ResourceComment parent);
    long countByUser(User user);
}
