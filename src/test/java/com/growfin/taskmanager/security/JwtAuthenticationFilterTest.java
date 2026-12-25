package com.growfin.taskmanager.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    @Test
    void permitsNonApiAndLoginRoutesWithoutToken() throws Exception {
        JwtService jwt = mock(JwtService.class);
        TokenBucketRateLimiter limiter = mock(TokenBucketRateLimiter.class);
        when(limiter.consume(anyString())).thenReturn(new RateLimitDecision(true, 100, 99, 0));
        when(limiter.consume(anyString())).thenReturn(new RateLimitDecision(true, 100, 99, 0));
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, limiter);
        FilterChain chain = mock(FilterChain.class);
        for (String path : new String[]{"/mock/email", "/api/auth/register", "/api/auth/login"}) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, chain);
            assertEquals(200, response.getStatus());
        }
        verify(chain, times(3)).doFilter(any(), any());
    }

    @Test
    void protectsApiAndAcceptsValidBearerToken() throws Exception {
        JwtService jwt = mock(JwtService.class);
        AuthenticatedUser user = new AuthenticatedUser(8, false);
        when(jwt.validate("good")).thenReturn(user);
        TokenBucketRateLimiter limiter = mock(TokenBucketRateLimiter.class);
        when(limiter.consume("user:8")).thenReturn(new RateLimitDecision(true, 100, 99, 0));
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, limiter);
        FilterChain chain = mock(FilterChain.class);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tasks");
        request.addHeader("Authorization", "Bearer good");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, chain);
        assertSame(user, request.getAttribute(JwtAuthenticationFilter.USER_ATTRIBUTE));
        verify(chain).doFilter(request, response);
    }

    @Test
    void rejectsMissingMalformedAndInvalidBearerTokens() throws Exception {
        JwtService jwt = mock(JwtService.class);
        when(jwt.validate("bad")).thenThrow(new IllegalArgumentException("invalid"));
        TokenBucketRateLimiter limiter = mock(TokenBucketRateLimiter.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, limiter);
        FilterChain chain = mock(FilterChain.class);
        for (String header : new String[]{null, "Basic nope", "Bearer bad"}) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tasks");
            if (header != null) request.addHeader("Authorization", header);
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, chain);
            assertEquals(401, response.getStatus());
            assertTrue(response.getContentAsString().contains("Unauthorized"));
        }
        verifyNoInteractions(chain);
    }

    @Test
    void protectsExactApiRootAsWell() throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(mock(JwtService.class),
                mock(TokenBucketRateLimiter.class));
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/api"), response, mock(FilterChain.class));
        assertEquals(401, response.getStatus());
    }

    @Test
    void returns429AndRetryAfterWhenTokenBucketIsEmpty() throws Exception {
        JwtService jwt = mock(JwtService.class);
        when(jwt.validate("good")).thenReturn(new AuthenticatedUser(8, false));
        TokenBucketRateLimiter limiter = mock(TokenBucketRateLimiter.class);
        when(limiter.consume("user:8")).thenReturn(new RateLimitDecision(false, 10, 0, 3));
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, limiter);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tasks");
        request.addHeader("Authorization", "Bearer good");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, mock(FilterChain.class));
        assertEquals(429, response.getStatus());
        assertEquals("3", response.getHeader("Retry-After"));
        assertEquals("10", response.getHeader("X-RateLimit-Limit"));
    }

    @Test
    void rateLimitsLoginByRemoteAddress() throws Exception {
        TokenBucketRateLimiter limiter = mock(TokenBucketRateLimiter.class);
        when(limiter.consume("ip:127.0.0.1")).thenReturn(new RateLimitDecision(false, 2, 0, 1));
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(mock(JwtService.class), limiter);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("POST", "/api/auth/login"), response, mock(FilterChain.class));
        assertEquals(429, response.getStatus());
    }
}
