package com.dev.webhead.learning;

import com.dev.webhead.activity.ActivityService;
import com.dev.webhead.community.Community;
import com.dev.webhead.community.CommunityMember;
import com.dev.webhead.community.CommunityMemberRepository;
import com.dev.webhead.community.CommunityRepository;
import com.dev.webhead.learning.LearningDtos.ContentRequest;
import com.dev.webhead.learning.LearningDtos.ModuleResponse;
import com.dev.webhead.learning.LearningDtos.OrderRequest;
import com.dev.webhead.user.User;
import com.dev.webhead.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class LearningContentService {
    private final CommunityRepository communities;
    private final CommunityMemberRepository memberships;
    private final ModuleRepository modules;
    private final ResourceRepository resources;
    private final ResourceCleanupService cleanup;
    private final UserRepository users;
    private final ActivityService activity;

    public LearningContentService(CommunityRepository communities, CommunityMemberRepository memberships,
                                  ModuleRepository modules, ResourceRepository resources,
                                  ResourceCleanupService cleanup, UserRepository users,
                                  ActivityService activity) {
        this.communities = communities;
        this.memberships = memberships;
        this.modules = modules;
        this.resources = resources;
        this.cleanup = cleanup;
        this.users = users;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<ModuleResponse> listModules(String slug, String userId) {
        Community community = community(slug);
        User actor = user(userId);
        requireCommunityAccess(community, actor);
        return modules.findByCommunityOrderByPositionAsc(community).stream()
                .map(module -> moduleResponse(module, actor)).toList();
    }

    @Transactional
    public ModuleResponse createModule(String slug, ContentRequest request, String userId) {
        Community community = community(slug);
        User actor = user(userId);
        requireMember(community, actor);
        int nextPosition = modules.findByCommunityOrderByPositionAsc(community).stream()
                .mapToInt(LearningModule::getPosition).max().orElse(-1) + 1;
        LearningModule module = modules.save(new LearningModule(community, request.title().trim(),
                trim(request.description()), actor, nextPosition));
        activity.record(community, actor, "MODULE_CREATED", "MODULE", module.getId());
        return moduleResponse(module, actor);
    }

    @Transactional(readOnly = true)
    public ModuleResponse getModule(String id, String userId) {
        LearningModule module = module(id);
        User actor = user(userId);
        requireCommunityAccess(module.getCommunity(), actor);
        return moduleResponse(module, actor);
    }

    @Transactional
    public ModuleResponse updateModule(String id, ContentRequest request, String userId) {
        LearningModule module = module(id);
        User actor = user(userId);
        requireContributorOrModerator(module.getCommunity(), module.getCreator(), actor);
        module.update(request.title().trim(), trim(request.description()));
        return moduleResponse(module, actor);
    }

    @Transactional
    public void deleteModule(String id, String userId) {
        LearningModule module = module(id);
        requireContributorOrModerator(module.getCommunity(), module.getCreator(), user(userId));
        cleanup.deleteModuleFiles(module);
        modules.delete(module);
    }

    @Transactional
    public void reorderModules(String slug, OrderRequest request, String userId) {
        Community community = community(slug);
        requireMember(community, user(userId));
        List<LearningModule> ordered = modules.findByCommunityOrderByPositionAsc(community);
        validateOrder(ordered.stream().map(module -> module.getId().toString()).toList(), request.ids());
        for (int i = 0; i < ordered.size(); i++) ordered.get(i).setPosition(-i - 1);
        modules.flush();
        for (int position = 0; position < ordered.size(); position++) {
            int currentPosition = position;
            ordered.stream().filter(module -> module.getId().toString().equals(request.ids().get(currentPosition)))
                    .findFirst().orElseThrow().setPosition(currentPosition);
        }
    }

    private ModuleResponse moduleResponse(LearningModule module, User viewer) {
        String role = memberships.findByCommunityAndUser(module.getCommunity(), viewer)
                .map(CommunityMember::getRole).orElse(null);
        return new ModuleResponse(module.getId().toString(), module.getCommunity().getSlug(), module.getTitle(),
                module.getDescription(), module.getCreator().getUsername(), role, module.getPosition(),
                resources.countByModuleAndStatus(module, "PUBLISHED"));
    }

    private Community community(String slug) {
        return communities.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
    }

    private LearningModule module(String id) {
        return modules.findById(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Module not found"));
    }

    private User user(String id) {
        return users.findById(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private void requireCommunityAccess(Community community, User actor) {
        if ("PRIVATE".equals(community.getVisibility())) requireMember(community, actor);
    }

    private void requireMember(Community community, User actor) {
        if (memberships.findByCommunityAndUser(community, actor).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Community membership required");
        }
    }

    private void requireContributorOrModerator(Community community, User creator, User actor) {
        CommunityMember membership = memberships.findByCommunityAndUser(community, actor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Community membership required"));
        if (creator.getId().equals(actor.getId())) return;
        if (!"OWNER".equals(membership.getRole()) && !"MODERATOR".equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the contributor or a moderator can do this");
        }
    }

    private void validateOrder(List<String> current, List<String> requested) {
        if (requested == null || requested.size() != current.size() ||
                new HashSet<>(requested).size() != requested.size() ||
                !new HashSet<>(requested).equals(new HashSet<>(current))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order must include every item exactly once");
        }
    }

    private UUID uuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid identifier");
        }
    }

    private String trim(String value) { return value == null ? null : value.trim(); }
}
