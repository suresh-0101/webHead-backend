package com.dev.webhead.learning;

import com.dev.webhead.learning.LearningDtos.*;
import jakarta.validation.Valid;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@RestController
public class ResourceController {
    private final ResourceService resources;

    public ResourceController(ResourceService resources) {
        this.resources = resources;
    }

    @GetMapping("/api/modules/{moduleId}/resources")
    public List<ResourceResponse> list(@PathVariable String moduleId,
                                       @RequestParam(required = false) String category,
                                       @RequestParam(defaultValue = "newest") String sort,
                                       @AuthenticationPrincipal String userId) {
        return resources.list(moduleId, category, sort, userId);
    }

    @GetMapping("/api/modules/{moduleId}/resource-categories")
    public List<ResourceCategoryCount> categories(@PathVariable String moduleId,
                                                   @AuthenticationPrincipal String userId) {
        return resources.categoryCounts(moduleId, userId);
    }

    @PostMapping("/api/modules/{moduleId}/resources")
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse create(@PathVariable String moduleId,
                                  @Valid @RequestBody CreateResourceRequest request,
                                  @AuthenticationPrincipal String userId) {
        return resources.create(moduleId, request, userId);
    }

    @PostMapping(value = "/api/modules/{moduleId}/resources/pdf",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse uploadPdf(@PathVariable String moduleId,
                                      @RequestParam String title,
                                      @RequestParam(required = false) String description,
                                      @RequestParam("file") MultipartFile file,
                                      @AuthenticationPrincipal String userId) {
        return resources.createPdf(moduleId, title, description, file, userId);
    }

    @GetMapping("/api/resources/{id}")
    public ResourceResponse get(@PathVariable String id,
                                @AuthenticationPrincipal String userId) {
        return resources.get(id, userId);
    }

    @GetMapping("/api/resources/{id}/file")
    public ResponseEntity<InputStreamResource> pdf(@PathVariable String id,
                                                   @AuthenticationPrincipal String userId) throws IOException {
        Path file = resources.pdfFile(id, userId);
        System.out.println("file path :"+file);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(Files.size(file))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"resource.pdf\"")
                .body(new InputStreamResource(Files.newInputStream(file)));
    }

    @PatchMapping("/api/resources/{id}")
    public ResourceResponse update(@PathVariable String id,
                                   @Valid @RequestBody UpdateResourceRequest request,
                                   @AuthenticationPrincipal String userId) {
        return resources.update(id, request, userId);
    }

    @DeleteMapping("/api/resources/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @AuthenticationPrincipal String userId) {
        resources.delete(id, userId);
    }

    @PostMapping("/api/resources/{id}/vote")
    public ResourceResponse vote(@PathVariable String id, @Valid @RequestBody VoteRequest request,
                                 @AuthenticationPrincipal String userId) {
        return resources.vote(id, request.voteType(), userId);
    }

    @DeleteMapping("/api/resources/{id}/vote")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeVote(@PathVariable String id, @AuthenticationPrincipal String userId) {
        resources.removeVote(id, userId);
    }

    @GetMapping("/api/resources/{id}/comments")
    public List<CommentResponse> comments(@PathVariable String id,
                                          @AuthenticationPrincipal String userId) {
        return resources.comments(id, userId);
    }

    @PostMapping("/api/resources/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@PathVariable String id,
                                      @Valid @RequestBody CommentRequest request,
                                      @AuthenticationPrincipal String userId) {
        return resources.addComment(id, request, userId);
    }

    @PatchMapping("/api/comments/{id}")
    public CommentResponse editComment(@PathVariable String id, @RequestBody CommentRequest request,
                                       @AuthenticationPrincipal String userId) {
        return resources.editComment(id, request.content(), userId);
    }

    @DeleteMapping("/api/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable String id, @AuthenticationPrincipal String userId) {
        resources.deleteComment(id, userId);
    }

    @PostMapping("/api/resources/{id}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse report(@PathVariable String id, @Valid @RequestBody ResourceReportRequest request,
                                 @AuthenticationPrincipal String userId) {
        return resources.report(id, request, userId);
    }

    @GetMapping("/api/communities/{slug}/reports")
    public List<ReportResponse> reports(@PathVariable String slug,
                                        @RequestParam(required = false) String status,
                                        @AuthenticationPrincipal String userId) {
        return resources.reports(slug, status, userId);
    }

    @PatchMapping("/api/reports/{id}")
    public ReportResponse reviewReport(@PathVariable String id,
                                       @Valid @RequestBody ReviewReportRequest request,
                                       @AuthenticationPrincipal String userId) {
        return resources.reviewReport(id, request, userId);
    }
}
