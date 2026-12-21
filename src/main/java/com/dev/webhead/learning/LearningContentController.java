package com.dev.webhead.learning;

import com.dev.webhead.learning.LearningDtos.ContentRequest;
import com.dev.webhead.learning.LearningDtos.ModuleResponse;
import com.dev.webhead.learning.LearningDtos.OrderRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class LearningContentController {
    private final LearningContentService content;

    public LearningContentController(LearningContentService content) {
        this.content = content;
    }

    @GetMapping("/api/communities/{slug}/modules")
    public List<ModuleResponse> listModules(@PathVariable String slug,
                                            @AuthenticationPrincipal String userId) {
        return content.listModules(slug, userId);
    }

    @PostMapping("/api/communities/{slug}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleResponse createModule(@PathVariable String slug,
                                       @Valid @RequestBody ContentRequest request,
                                       @AuthenticationPrincipal String userId) {
        return content.createModule(slug, request, userId);
    }

    @PutMapping("/api/communities/{slug}/modules/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorderModules(@PathVariable String slug,
                               @RequestBody OrderRequest request,
                               @AuthenticationPrincipal String userId) {
        content.reorderModules(slug, request, userId);
    }

    @GetMapping("/api/modules/{id}")
    public ModuleResponse getModule(@PathVariable String id,
                                    @AuthenticationPrincipal String userId) {
        return content.getModule(id, userId);
    }

    @PutMapping("/api/modules/{id}")
    public ModuleResponse updateModule(@PathVariable String id,
                                       @Valid @RequestBody ContentRequest request,
                                       @AuthenticationPrincipal String userId) {
        return content.updateModule(id, request, userId);
    }

    @DeleteMapping("/api/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable String id,
                             @AuthenticationPrincipal String userId) {
        content.deleteModule(id, userId);
    }

}
