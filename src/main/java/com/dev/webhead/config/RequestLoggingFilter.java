package com.dev.webhead.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
public class RequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long startTime = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
            int status = response.getStatus();
            String method = request.getMethod();
            String path = request.getRequestURI().replaceAll(
                    "(?i)(/api/invitations/)[^/]+(/accept)$", "$1{token}$2");

            if (status >= 500) {
                log.error("{} {} completed with status {} in {} ms", method, path, status, durationMillis);
            } else if (status >= 400) {
                log.warn("{} {} completed with status {} in {} ms", method, path, status, durationMillis);
            } else {
                log.info("{} {} completed with status {} in {} ms", method, path, status, durationMillis);
            }
        }
    }
}
