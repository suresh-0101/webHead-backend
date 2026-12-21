package com.dev.webhead.community;

import com.dev.webhead.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommunityMemberRepository extends JpaRepository<CommunityMember, UUID> {
    Optional<CommunityMember> findByCommunityAndUser(Community community, User user);
    List<CommunityMember> findByUserOrderByJoinedAtDesc(User user);
    List<CommunityMember> findByCommunityOrderByJoinedAtAsc(Community community);
    List<CommunityMember> findByCommunityAndRoleIn(Community community, List<String> roles);
    long countByCommunity(Community community);
    void deleteByCommunityAndUser(Community community, User user);
    void deleteAllByCommunity(Community community);
}
