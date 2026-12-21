package com.dev.webhead.learning;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class LearningDtos {
    private LearningDtos() {}

    public record ContentRequest(
            @NotBlank @Size(min = 2, max = 150) String title,
            @Size(max = 5000) String description) {}

    public record OrderRequest(List<String> ids) {}

    public record CreateResourceRequest(
            @NotBlank @Size(min = 2, max = 200) String title,
            @Size(max = 10000) String description,
            @NotBlank @Pattern(regexp = "VIDEO|BLOG|DOCUMENTATION") String resourceType,
            @NotBlank @Size(max = 2048) String resourceUrl) {}

    public record UpdateResourceRequest(
            @NotBlank @Size(min = 2, max = 200) String title,
            @Size(max = 10000) String description,
            @Size(max = 2048) String resourceUrl) {}

    public record VoteRequest(@jakarta.validation.constraints.Min(-1) @jakarta.validation.constraints.Max(1) short voteType) {}

    public record CommentRequest(
            @NotBlank @Size(max = 5000) String content,
            String parentCommentId) {}

    public record ResourceReportRequest(
            @NotBlank @Size(max = 100) String reason,
            @Size(max = 5000) String description) {}

    public record ReviewReportRequest(
            @NotBlank @Pattern(regexp = "HIDDEN|REMOVED|DISMISSED") String action) {}

    public record ReportResponse(String id, String resourceId, String reporterUsername,
                                 String reason, String description, String status, String createdAt) {}

    public record ModuleResponse(String id, String communitySlug, String title, String description,
                                 String createdBy, String myRole, int position, long resourceCount) {}

    public record ResourceResponse(String id, String moduleId, String title, String description,
                                   String resourceType, String resourceUrl, String status,
                                   String createdBy, String createdByUsername, String myRole, String createdAt,
                                   long upvotes, long downvotes, long score, Short myVote, long commentCount) {}

    public record ResourceCategoryCount(String type, long count) {}

    public record CommentResponse(String id, String resourceId, String parentCommentId,
                                  String userId, String username, String fullName,
                                  String content, String createdAt, String updatedAt,
                                  List<CommentResponse> replies) {}
}
