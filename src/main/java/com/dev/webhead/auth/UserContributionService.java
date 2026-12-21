package com.dev.webhead.auth;

import com.dev.webhead.auth.AuthDtos.ContributionResponse;
import com.dev.webhead.learning.CommentRepository;
import com.dev.webhead.learning.ModuleRepository;
import com.dev.webhead.learning.ResourceRepository;
import com.dev.webhead.user.User;
import com.dev.webhead.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class UserContributionService {
    private final UserRepository users;
    private final ModuleRepository modules;
    private final ResourceRepository resources;
    private final CommentRepository comments;

    public UserContributionService(UserRepository users, ModuleRepository modules,
                                   ResourceRepository resources,
                                   CommentRepository comments) {
        this.users = users;
        this.modules = modules;
        this.resources = resources;
        this.comments = comments;
    }

    @Transactional(readOnly = true)
    public ContributionResponse get(String userId) {
        User user = users.findById(UUID.fromString(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        return new ContributionResponse(modules.countByCreator(user),
                resources.countByCreator(user), comments.countByUser(user));
    }
}
