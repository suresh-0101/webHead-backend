package com.dev.webhead.security;

import com.dev.webhead.auth.AuthDtos;
import com.dev.webhead.auth.AuthService;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class GoogleOAuth2SuccessHandler implements AuthenticationSuccessHandler {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AuthService authService;
    private final ObjectMapper objectMapper;
    private final String frontendOrigin;

    public GoogleOAuth2SuccessHandler(
            AuthService authService,
            ObjectMapper objectMapper,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.authService = authService;
        this.objectMapper = objectMapper;
        URI frontendUri = URI.create(frontendUrl);
        if (frontendUri.getHost() == null ||
                !("http".equals(frontendUri.getScheme()) || "https".equals(frontendUri.getScheme())) ||
                frontendUri.getUserInfo() != null || frontendUri.getQuery() != null ||
                frontendUri.getFragment() != null ||
                (frontendUri.getPath() != null && !frontendUri.getPath().isEmpty() && !"/".equals(frontendUri.getPath()))) {
            throw new IllegalArgumentException("app.frontend-url must be an HTTP(S) origin");
        }
        this.frontendOrigin = frontendUri.getScheme() + "://" + frontendUri.getRawAuthority();
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User principal = (OAuth2User) authentication.getPrincipal();
        String providerUserId = principal.getAttribute("sub");
        String email = principal.getAttribute("email");
        String name = principal.getAttribute("name");
        String picture = principal.getAttribute("picture");

        AuthDtos.AuthResponse tokens = authService.googleLogin(providerUserId, email, name, picture);
        String payload = objectMapper.writeValueAsString(tokens)
                .replace("&", "\\u0026")
                .replace("<", "\\u003c")
                .replace(">", "\\u003e");
        byte[] nonceBytes = new byte[24];
        SECURE_RANDOM.nextBytes(nonceBytes);
        String nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(nonceBytes);

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("text/html;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Content-Security-Policy",
                "default-src 'none'; script-src 'nonce-" + nonce + "'; base-uri 'none'; frame-ancestors 'none'");
        response.getWriter().write("""
                <!doctype html>
                <html lang="en">
                <head><meta charset="UTF-8"><title>Sign-in complete</title></head>
                <body>
                <p id="message">Finishing sign-in…</p>
                <script nonce="%s">
                  const auth = %s;
                  if (window.opener) {
                    window.opener.postMessage({ type: "webhead:oauth-success", payload: auth }, "%s");
                    window.close();
                  } else {
                    document.getElementById("message").textContent =
                      "Sign-in is complete. Return to the Community Learning tab.";
                  }
                </script>
                </body>
                </html>
                """.formatted(nonce, payload, frontendOrigin));
    }
}
