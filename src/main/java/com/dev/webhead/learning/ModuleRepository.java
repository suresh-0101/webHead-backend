package com.dev.webhead.learning;

import com.dev.webhead.community.Community;
import com.dev.webhead.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ModuleRepository extends JpaRepository<LearningModule, UUID> {
    List<LearningModule> findByCommunityOrderByPositionAsc(Community community);
    long countByCreator(User creator);
}
