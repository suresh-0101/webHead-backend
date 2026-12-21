package com.dev.webhead.community;

import com.dev.webhead.user.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JoinRequestRepository extends JpaRepository<JoinRequest, UUID> {
    Optional<JoinRequest> findByCommunityAndUser(Community community, User user);
    List<JoinRequest> findByCommunityAndStatusOrderByCreatedAtAsc(Community community, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from JoinRequest r where r.id = :id")
    Optional<JoinRequest> findByIdForUpdate(@Param("id") UUID id);
}
