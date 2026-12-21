package com.dev.webhead.community;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface InvitationLinkRepository extends JpaRepository<InvitationLink, UUID> {
    java.util.List<InvitationLink> findByCommunityOrderByCreatedAtDesc(Community community);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InvitationLink i where i.id = :id")
    Optional<InvitationLink> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InvitationLink i where i.tokenHash = :tokenHash")
    Optional<InvitationLink> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);
}
