package com.dev.webhead.auth;

import com.dev.webhead.auth.AuthDtos.ProfileUpdateRequest;
import com.dev.webhead.auth.AuthDtos.UserResponse;
import com.dev.webhead.auth.AuthDtos.ContributionResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
public class UserController {
    private final AuthService authService;
    private final UserContributionService contributions;

    public UserController(AuthService authService, UserContributionService contributions) {
        this.authService = authService;
        this.contributions = contributions;
    }

    @GetMapping
    public UserResponse getProfile(@AuthenticationPrincipal String userId) {
        return authService.findUser(userId);
    }

    @PatchMapping
    public UserResponse updateProfile(@Valid @RequestBody ProfileUpdateRequest request,
                                      @AuthenticationPrincipal String userId) {
        return authService.updateProfile(userId, request);
    }

    @GetMapping("/contributions")
    public ContributionResponse contributions(@AuthenticationPrincipal String userId) {
        return contributions.get(userId);
    }
}
