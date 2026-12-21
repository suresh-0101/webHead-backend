package com.dev.webhead.learning;

import com.dev.webhead.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResourceVoteRepository extends JpaRepository<ResourceVote, UUID> {
    Optional<ResourceVote> findByResourceAndUser(LearningResource resource, User user);
    long countByResourceAndVoteType(LearningResource resource, short voteType);

    @Query("select v.resource.id, sum(v.voteType) from ResourceVote v group by v.resource.id order by sum(v.voteType) desc")
    List<Object[]> findResourceScores();
}
