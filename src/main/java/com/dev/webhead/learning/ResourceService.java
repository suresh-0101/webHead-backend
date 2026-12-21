package com.dev.webhead.learning;

import com.dev.webhead.activity.ActivityService;
import com.dev.webhead.community.*;
import com.dev.webhead.learning.LearningDtos.*;
import com.dev.webhead.user.User;
import com.dev.webhead.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Service
public class ResourceService {
    private final ResourceRepository resources;
    private final ModuleRepository modules;
    private final ResourceVoteRepository votes;
    private final CommentRepository comments;
    private final ContentReportRepository reports;
    private final CommunityRepository communities;
    private final CommunityMemberRepository memberships;
    private final UserRepository users;
    private final ResourceFileStorage files;
    private final ActivityService activity;

    public ResourceService(ResourceRepository resources, ModuleRepository modules,
                           ResourceVoteRepository votes, CommentRepository comments,
                           ContentReportRepository reports, CommunityRepository communities,
                           CommunityMemberRepository memberships,
                           UserRepository users, ResourceFileStorage files, ActivityService activity) {
        this.resources = resources;
        this.modules = modules;
        this.votes = votes;
        this.comments = comments;
        this.reports = reports;
        this.communities = communities;
        this.memberships = memberships;
        this.users = users;
        this.files = files;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> list(String moduleId, String category, String sort, String userId) {
        LearningModule module = module(moduleId);
        User actor = user(userId);
        requireCommunityAccess(module.getCommunity(), actor);
        List<LearningResource> found = category == null || category.isBlank()
                ? resources.findByModuleAndStatusOrderByCreatedAtDesc(module, "PUBLISHED")
                : resources.findByModuleAndResourceTypeAndStatusOrderByCreatedAtDesc(
                        module, normalizeCategory(category), "PUBLISHED");
        if ("oldest".equalsIgnoreCase(sort)) {
            found = found.stream().sorted(Comparator.comparing(LearningResource::getCreatedAt)).toList();
        } else if ("popular".equalsIgnoreCase(sort)) {
            found = found.stream().sorted(Comparator.comparingLong(this::score).reversed()
                    .thenComparing(LearningResource::getCreatedAt, Comparator.reverseOrder())).toList();
        } else if (sort != null && !sort.isBlank() && !"newest".equalsIgnoreCase(sort)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort must be popular, newest, or oldest");
        }
        return found.stream().map(resource -> resourceResponse(resource, actor)).toList();
    }

    @Transactional(readOnly = true)
    public List<ResourceCategoryCount> categoryCounts(String moduleId, String userId) {
        LearningModule module = module(moduleId);
        requireCommunityAccess(module.getCommunity(), user(userId));
        return List.of("VIDEO", "BLOG", "DOCUMENTATION", "PDF").stream()
                .map(type -> new ResourceCategoryCount(type,
                        resources.countByModuleAndResourceTypeAndStatus(module, type, "PUBLISHED")))
                .toList();
    }

    @Transactional
    public ResourceResponse create(String moduleId, CreateResourceRequest request, String userId) {
        LearningModule module = module(moduleId);
        User actor = user(userId);
        requireMember(module.getCommunity(), actor);
        String url = validateResourceUrl(request.resourceType(), request.resourceUrl());
        LearningResource resource = resources.save(new LearningResource(module, actor,
                request.title().trim(), trim(request.description()), request.resourceType(), url, null));
        activity.record(module.getCommunity(), actor, "RESOURCE_SHARED", "RESOURCE", resource.getId());
        return resourceResponse(resource, actor);
    }

    @Transactional
    public ResourceResponse createPdf(String moduleId, String title, String description,
                                       MultipartFile file, String userId) {
        if (title == null || title.isBlank() || title.trim().length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title is required and must be at most 200 characters");
        }
        if (description != null && description.length() > 10000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description is too long");
        }
        LearningModule module = module(moduleId);
        User actor = user(userId);
        requireMember(module.getCommunity(), actor);
        String fileKey = files.storePdf(file);
        LearningResource resource = resources.saveAndFlush(new LearningResource(module, actor,
                title.trim(), trim(description), "PDF", null, fileKey));
        activity.record(module.getCommunity(), actor, "RESOURCE_SHARED", "RESOURCE", resource.getId());
        return resourceResponse(resource, actor);
    }

    @Transactional(readOnly = true)
    public ResourceResponse get(String id, String userId) {
        User actor = user(userId);
        LearningResource resource = resource(id);
        requireCommunityAccess(resource.getModule().getCommunity(), actor);
        requireResourceVisible(resource, actor);
        return resourceResponse(resource, actor);
    }

    @Transactional(readOnly = true)
    public Path pdfFile(String id, String userId) {
        User actor = user(userId);
        LearningResource resource = resource(id);
        requireCommunityAccess(resource.getModule().getCommunity(), actor);
        requireResourceVisible(resource, actor);
        if (!"PDF".equals(resource.getResourceType()) || resource.getFileKey() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PDF file not found");
        }
        Path path = files.resolve(resource.getFileKey());
        if (!Files.isRegularFile(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PDF file not found");
        }
        return path;
    }

    @Transactional
    public ResourceResponse update(String id, UpdateResourceRequest request, String userId) {
        User actor = user(userId);
        LearningResource resource = resource(id);
        requireMember(resource.getModule().getCommunity(), actor);
        requireContributorOrModerator(resource, actor);
        if (!"PUBLISHED".equals(resource.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only published resources can be edited");
        }
        String url = "PDF".equals(resource.getResourceType()) ? null
                : validateResourceUrl(resource.getResourceType(), request.resourceUrl());
        resource.update(request.title().trim(), trim(request.description()), url);
        return resourceResponse(resource, actor);
    }

    @Transactional
    public void delete(String id, String userId) {
        LearningResource resource = resource(id);
        User actor = user(userId);
        requireMember(resource.getModule().getCommunity(), actor);
        requireContributorOrModerator(resource, actor);
        String fileKey = resource.getFileKey();
        resources.delete(resource);
        if (fileKey != null) files.delete(fileKey);
    }

    @Transactional
    public ResourceResponse vote(String id, short voteType, String userId) {
        if (voteType != -1 && voteType != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vote type must be -1 or 1");
        }
        User actor = user(userId);
        LearningResource resource = resource(id);
        requireMember(resource.getModule().getCommunity(), actor);
        if (!"PUBLISHED".equals(resource.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found");
        }
        Optional<ResourceVote> existing = votes.findByResourceAndUser(resource, actor);
        if (existing.isEmpty()) {
            votes.save(new ResourceVote(resource, actor, voteType));
        } else if (existing.get().getVoteType() != voteType) {
            existing.get().change(voteType);
        } else {
            return resourceResponse(resource, actor);
        }
        activity.record(resource.getModule().getCommunity(), actor, "RESOURCE_VOTED",
                "RESOURCE", resource.getId());
        activity.notify(resource.getCreator(), actor, "RESOURCE_VOTED", resource.getId());
        return resourceResponse(resource, actor);
    }

    @Transactional
    public void removeVote(String id, String userId) {
        LearningResource resource = resource(id);
        User actor = user(userId);
        requireMember(resource.getModule().getCommunity(), actor);
        votes.findByResourceAndUser(resource, actor).ifPresent(votes::delete);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> comments(String resourceId, String userId) {
        LearningResource resource = resource(resourceId);
        User actor = user(userId);
        requireCommunityAccess(resource.getModule().getCommunity(), actor);
        requireResourceVisible(resource, actor);
        return comments.findByResourceAndParentIsNullOrderByCreatedAtAsc(resource).stream()
                .map(this::commentResponse).toList();
    }

    @Transactional
    public CommentResponse addComment(String resourceId, CommentRequest request, String userId) {
        LearningResource resource = resource(resourceId);
        User actor = user(userId);
        requireMember(resource.getModule().getCommunity(), actor);
        if (!"PUBLISHED".equals(resource.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found");
        }
        ResourceComment parent = null;
        if (request.parentCommentId() != null && !request.parentCommentId().isBlank()) {
            parent = comments.findById(uuid(request.parentCommentId()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parent comment not found"));
            if (!parent.getResource().getId().equals(resource.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reply must belong to the same resource");
            }
        }
        ResourceComment comment = comments.save(new ResourceComment(resource, actor, parent, request.content().trim()));
        activity.record(resource.getModule().getCommunity(), actor, "COMMENT_ADDED",
                "COMMENT", comment.getId());
        activity.notify(resource.getCreator(), actor, "RESOURCE_RESPONSE", resource.getId());
        if (parent != null) activity.notify(parent.getUser(), actor, "COMMENT_REPLY", comment.getId());
        return commentResponse(comment);
    }

    @Transactional
    public CommentResponse editComment(String commentId, String content, String userId) {
        ResourceComment comment = comment(commentId);
        User actor = user(userId);
        requireMember(comment.getResource().getModule().getCommunity(), actor);
        if (!comment.getUser().getId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the author can edit this comment");
        }
        if (content == null || content.isBlank() || content.length() > 5000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment must contain 1 to 5000 characters");
        }
        comment.edit(content.trim());
        return commentResponse(comment);
    }

    @Transactional
    public void deleteComment(String commentId, String userId) {
        ResourceComment comment = comment(commentId);
        User actor = user(userId);
        requireMember(comment.getResource().getModule().getCommunity(), actor);
        if (!comment.getUser().getId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the author can delete this comment");
        }
        comments.delete(comment);
    }

    @Transactional
    public ReportResponse report(String resourceId, ResourceReportRequest request, String userId) {
        LearningResource resource = resource(resourceId);
        User reporter = user(userId);
        requireMember(resource.getModule().getCommunity(), reporter);
        if (resource.getCreator().getId().equals(reporter.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot report your own resource");
        }
        if (reports.existsByResourceAndReporterAndStatus(resource, reporter, "PENDING")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already reported this resource");
        }
        ContentReport report = reports.save(new ContentReport(reporter, resource,
                request.reason().trim(), trim(request.description())));
        activity.notifyCommunityModerators(resource.getModule().getCommunity(), reporter,
                "CONTENT_REPORTED", report.getId());
        return reportResponse(report);
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> reports(String slug, String status, String userId) {
        Community community = community(slug);
        requireModerator(community, user(userId));
        String normalized = status == null || status.isBlank() ? "PENDING" : status.toUpperCase(Locale.ROOT);
        return reports.findByResource_Module_CommunityAndStatusOrderByCreatedAtDesc(community, normalized)
                .stream().map(this::reportResponse).toList();
    }

    @Transactional
    public ReportResponse reviewReport(String reportId, ReviewReportRequest request, String userId) {
        ContentReport report = reports.findById(uuid(reportId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));
        User actor = user(userId);
        LearningResource resource = report.getResource();
        requireModerator(resource.getModule().getCommunity(), actor);
        if (!"PENDING".equals(report.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Report has already been reviewed");
        }
        report.review(request.action(), actor);
        if ("HIDDEN".equals(request.action()) || "REMOVED".equals(request.action())) {
            resource.setStatus(request.action());
            activity.notify(resource.getCreator(), actor, "MODERATOR_ACTION", resource.getId());
        }
        return reportResponse(report);
    }

    private ResourceResponse resourceResponse(LearningResource resource, User actor) {
        long upvotes = votes.countByResourceAndVoteType(resource, (short) 1);
        long downvotes = votes.countByResourceAndVoteType(resource, (short) -1);
        Short myVote = votes.findByResourceAndUser(resource, actor).map(ResourceVote::getVoteType).orElse(null);
        String myRole = memberships.findByCommunityAndUser(resource.getModule().getCommunity(), actor)
                .map(CommunityMember::getRole).orElse(null);
        String url = "PDF".equals(resource.getResourceType())
                ? "/api/resources/" + resource.getId() + "/file" : resource.getResourceUrl();
        return new ResourceResponse(resource.getId().toString(), resource.getModule().getId().toString(),
                resource.getTitle(), resource.getDescription(), resource.getResourceType(), url,
                resource.getStatus(), resource.getCreator().getId().toString(), resource.getCreator().getUsername(),
                myRole, resource.getCreatedAt().toString(), upvotes, downvotes, upvotes - downvotes, myVote,
                comments.countByResource(resource));
    }

    private CommentResponse commentResponse(ResourceComment comment) {
        return new CommentResponse(comment.getId().toString(), comment.getResource().getId().toString(),
                comment.getParent() == null ? null : comment.getParent().getId().toString(),
                comment.getUser().getId().toString(), comment.getUser().getUsername(),
                comment.getUser().getFullName(), comment.getContent(), comment.getCreatedAt().toString(),
                comment.getUpdatedAt().toString(),
                comments.findByParentOrderByCreatedAtAsc(comment).stream().map(this::commentResponse).toList());
    }

    private ReportResponse reportResponse(ContentReport report) {
        return new ReportResponse(report.getId().toString(), report.getResource().getId().toString(),
                report.getReporter().getUsername(), report.getReason(), report.getDescription(),
                report.getStatus(), report.getCreatedAt().toString());
    }

    private long score(LearningResource resource) {
        return votes.countByResourceAndVoteType(resource, (short) 1)
                - votes.countByResourceAndVoteType(resource, (short) -1);
    }

    private String validateResourceUrl(String resourceType, String rawUrl) {
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
            String scheme = uri.getScheme();
            if (uri.getHost() == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resource URL must be a valid HTTP(S) URL");
        }
        String host = uri.getHost();
        if ("VIDEO".equals(resourceType) && !("youtu.be".equalsIgnoreCase(host)
                || "youtube.com".equalsIgnoreCase(host)
                || "www.youtube.com".equalsIgnoreCase(host)
                || "m.youtube.com".equalsIgnoreCase(host))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Video resources must use a YouTube URL");
        }
        return uri.toString();
    }

    private String normalizeCategory(String category) {
        String normalized = category.trim().toUpperCase(Locale.ROOT);
        if (!List.of("VIDEO", "BLOG", "DOCUMENTATION", "PDF").contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown resource category");
        }
        return normalized;
    }

    private void requireResourceVisible(LearningResource resource, User actor) {
        if ("PUBLISHED".equals(resource.getStatus())) return;
        boolean manager = memberships.findByCommunityAndUser(resource.getModule().getCommunity(), actor)
                .map(member -> "OWNER".equals(member.getRole()) || "MODERATOR".equals(member.getRole()))
                .orElse(false);
        if (!manager) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found");
    }

    private void requireContributorOrModerator(LearningResource resource, User actor) {
        Community community = resource.getModule().getCommunity();
        CommunityMember membership = memberships.findByCommunityAndUser(community, actor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Community membership required"));
        if (resource.getCreator().getId().equals(actor.getId())) return;
        if (!"OWNER".equals(membership.getRole()) && !"MODERATOR".equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the contributor or a moderator can do this");
        }
    }

    private void requireModerator(Community community, User actor) {
        String role = memberships.findByCommunityAndUser(community, actor)
                .map(CommunityMember::getRole)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Community membership required"));
        if (!"OWNER".equals(role) && !"MODERATOR".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Owner or moderator permission required");
        }
    }

    private void requireCommunityAccess(Community community, User actor) {
        if ("PRIVATE".equals(community.getVisibility())) requireMember(community, actor);
    }

    private void requireMember(Community community, User actor) {
        if (memberships.findByCommunityAndUser(community, actor).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Community membership required");
        }
    }

    private LearningResource resource(String id) {
        return resources.findById(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found"));
    }

    private Community community(String slug) {
        return communities.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
    }

    private LearningModule module(String id) {
        return modules.findById(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Module not found"));
    }

    private ResourceComment comment(String id) {
        return comments.findById(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
    }

    private User user(String id) {
        return users.findById(uuid(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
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
