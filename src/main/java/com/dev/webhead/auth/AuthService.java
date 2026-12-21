package com.dev.webhead.auth;

import com.dev.webhead.auth.AuthDtos.*;
import com.dev.webhead.security.JwtService;
import com.dev.webhead.user.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final AuthIdentityRepository identities;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long refreshDays;

    public AuthService(UserRepository users, AuthIdentityRepository identities,
                       RefreshTokenRepository refreshTokens, PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       @Value("${app.jwt.refresh-token-days:30}") long refreshDays) {
        this.users = users;
        this.identities = identities;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshDays = refreshDays;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        String username = request.username().trim();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        }
        User user = new User(username, email, passwordEncoder.encode(request.password()),
                request.fullName() == null ? null : request.fullName().trim());
        users.save(user);
        log.info("User registered id={}", user.getId());
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim().toLowerCase())
                .orElseThrow(() -> {
                    log.warn("Login rejected: invalid credentials");
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
                });
        if (!user.isActive() || user.getPasswordHash() == null ||
                !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Login rejected: invalid credentials");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        log.info("User authenticated id={}", user.getId());
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(String rawToken) {
        RefreshToken stored = refreshTokens.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));
        if (!stored.isUsable(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }
        stored.revoke();
        return issueTokens(stored.getUser());
    }

    @Transactional
    public void logout(String rawToken) {
        refreshTokens.findByTokenHash(hash(rawToken)).ifPresent(RefreshToken::revoke);
    }

    @Transactional
    public AuthResponse googleLogin(String providerUserId, String email, String name, String picture) {
        User user = identities.findByProviderAndProviderUserId("google", providerUserId)
                .map(AuthIdentity::getUser)
                .orElseGet(() -> users.findByEmailIgnoreCase(email.toLowerCase())
                        .map(existing -> {
                            identities.save(new AuthIdentity(existing, "google", providerUserId));
                            return existing;
                        })
                        .orElseGet(() -> {
                            String base = email.split("@", 2)[0].replaceAll("[^a-zA-Z0-9_]", "_");
                            String username = uniqueUsername(base);
                            User created = new User(username, email.toLowerCase(), null, name);
                            created.setProfileImage(picture);
                            users.save(created);
                            identities.save(new AuthIdentity(created, "google", providerUserId));
                            return created;
                        }));
        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is inactive");
        }
        log.info("Google authentication succeeded userId={}", user.getId());
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public UserResponse findUser(String userId) {
        User user = users.findById(UUID.fromString(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        return toResponse(user);
    }

    @Transactional
    public UserResponse updateProfile(String userId, ProfileUpdateRequest request) {
        User user = users.findById(UUID.fromString(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        String username = normalizeRequired(request.username(), "Username");
        String email = normalizeRequired(request.email(), "Email");
        if (username != null && users.existsByUsernameIgnoreCaseAndIdNot(username, user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        }
        if (email != null && users.existsByEmailIgnoreCaseAndIdNot(email, user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        user.updateProfile(username, email,
                normalizeOptional(request.fullName()),
                normalizeOptional(request.profileImage()),
                normalizeOptional(request.bio()));
        return toResponse(user);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.createAccessToken(user);
        String rawRefresh = UUID.randomUUID().toString() + UUID.randomUUID();
        refreshTokens.save(new RefreshToken(user, hash(rawRefresh),
                Instant.now().plusSeconds(refreshDays * 24 * 60 * 60)));
        return new AuthResponse(accessToken, rawRefresh, toResponse(user));
    }

    private String uniqueUsername(String base) {
        String candidate = base;
        int suffix = 1;
        while (users.existsByUsernameIgnoreCase(candidate)) {
            candidate = base + suffix++;
        }
        return candidate.substring(0, Math.min(candidate.length(), 50));
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(user.getId().toString(), user.getUsername(), user.getEmail(),
                user.getFullName(), user.getProfileImage(), user.getBio(), user.getCreatedAt().toString());
    }

    private String normalizeRequired(String value, String field) {
        if (value == null) return null;
        String normalized = value.trim();
        if (normalized.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " cannot be blank");
        return normalized;
    }

    private String normalizeOptional(String value) {
        if (value == null) return null;
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
