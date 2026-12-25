package com.growfin.taskmanager.security;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter implements Filter {

    public static final String USER_ATTRIBUTE = AuthenticatedUser.class.getName();
    private final JwtService jwtService;
    private final TokenBucketRateLimiter limiter;

    public JwtAuthenticationFilter(JwtService jwtService, TokenBucketRateLimiter limiter) {
        this.jwtService = jwtService;
        this.limiter = limiter;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = httpRequest.getRequestURI();
        if (!path.equals("/api") && !path.startsWith("/api/")) {
            chain.doFilter(request, response);
            return;
        }
        if (path.equals("/api/auth/register") || path.equals("/api/auth/login")) {
            if (rateLimited(httpResponse, "ip:" + httpRequest.getRemoteAddr())) return;
            chain.doFilter(request, response);
            return;
        }
        String authorization = httpRequest.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            reject(httpResponse);
            return;
        }
        try {
            AuthenticatedUser authenticatedUser = jwtService.validate(authorization.substring(7));
            if (rateLimited(httpResponse, "user:" + authenticatedUser.userId())) return;
            httpRequest.setAttribute(USER_ATTRIBUTE, authenticatedUser);
            chain.doFilter(request, response);
        } catch (IllegalArgumentException exception) {
            reject(httpResponse);
        }
    }

    private void reject(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"A valid bearer token is required\"}");
    }

    private boolean rateLimited(HttpServletResponse response, String key)
            throws IOException {
        RateLimitDecision decision = limiter.consume(key);
        response.setHeader("X-RateLimit-Limit", Integer.toString(decision.limit()));
        response.setHeader("X-RateLimit-Remaining", Integer.toString(decision.remaining()));
        if (decision.allowed()) return false;
        response.setStatus(429);
        response.setHeader("Retry-After", Long.toString(decision.retryAfterSeconds()));
        response.setContentType("application/json");
        response.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded\"}");
        return true;
    }
}
