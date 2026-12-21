package com.dev.webhead.community;

import com.dev.webhead.community.CommunityDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/communities")
public class CommunityController {
    private final CommunityService communityService;

    public CommunityController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @GetMapping
    public List<CommunityResponse> browse(@RequestParam(required = false) String search,
                                         @AuthenticationPrincipal String userId) {
        return communityService.browse(search, userId);
    }

    @GetMapping("/me")
    public List<CommunityResponse> myCommunities(@AuthenticationPrincipal String userId) {
        return communityService.myCommunities(userId);
    }

    @GetMapping("/{slug}")
    public CommunityResponse get(@PathVariable String slug,
                                 @AuthenticationPrincipal String userId) {
        return communityService.getBySlug(slug, userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommunityResponse create(@Valid @RequestBody CreateCommunityRequest request,
                                    @AuthenticationPrincipal String userId) {
        return communityService.create(request, userId);
    }

    @PutMapping("/{slug}")
    public CommunityResponse update(@PathVariable String slug,
                                    @Valid @RequestBody UpdateCommunityRequest request,
                                    @AuthenticationPrincipal String userId) {
        return communityService.update(slug, request, userId);
    }

    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug,
                       @AuthenticationPrincipal String userId) {
        communityService.delete(slug, userId);
    }

    @PostMapping("/{slug}/join")
    public CommunityResponse join(@PathVariable String slug,
                                  @AuthenticationPrincipal String userId) {
        return communityService.join(slug, userId);
    }

    @DeleteMapping("/{slug}/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@PathVariable String slug,
                      @AuthenticationPrincipal String userId) {
        communityService.leave(slug, userId);
    }
}
