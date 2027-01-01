
package com.nexus.nexus_server.security;

import com.nexus.nexus_server.auth.entity.AppUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private static final String TOKEN = "valid-test-token";
    private static final String EMAIL = "admin@nexus.com";

    private JwtService jwtService;
    private CustomUserDetailsService userDetailsService;
    private JwtAuthenticationFilter filter;

    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain filterChain;
    private CustomUserDetails userDetails;
    private AppUser user;

    @BeforeEach
    void setUp() {
        jwtService = mock(JwtService.class);
        userDetailsService = mock(CustomUserDetailsService.class);

        filter = new JwtAuthenticationFilter(
                jwtService,
                userDetailsService
        );

        ReflectionTestUtils.setField(filter, "securityEnabled", true);

        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        filterChain = mock(FilterChain.class);

        userDetails = mock(CustomUserDetails.class);
        user = mock(AppUser.class);

        when(request.getHeader("Authorization"))
                .thenReturn("Bearer " + TOKEN);

        when(request.getMethod()).thenReturn("GET");
        when(request.getServletPath()).thenReturn("/api/test");

        when(jwtService.extractUsername(TOKEN)).thenReturn(EMAIL);
        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenReturn(userDetails);

        when(userDetails.getUsername()).thenReturn(EMAIL);
        when(userDetails.isEnabled()).thenReturn(true);
        when(userDetails.isAccountNonLocked()).thenReturn(true);
        when(userDetails.getUser()).thenReturn(user);

        when(jwtService.isTokenValid(TOKEN, userDetails))
                .thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldRejectNormalRequestWhenInitialPasswordMustBeChanged()
            throws Exception {

        when(user.isMustChangePassword()).thenReturn(true);

        filter.doFilter(request, response, filterChain);

        verify(response).sendError(
                HttpServletResponse.SC_FORBIDDEN,
                "You must change your initial password before accessing the system."
        );

        verify(filterChain, never())
                .doFilter(request, response);
    }

    @Test
    void shouldAllowChangePasswordRequestWhenInitialPasswordMustBeChanged()
            throws Exception {

        when(user.isMustChangePassword()).thenReturn(true);

        when(request.getMethod()).thenReturn("PATCH");
        when(request.getServletPath())
                .thenReturn("/api/auth/change-password");

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(response, never()).sendError(
                anyInt(),
                anyString()
        );
    }

    @Test
    void shouldAllowNormalRequestWhenInitialPasswordIsAlreadyChanged()
            throws Exception {

        when(user.isMustChangePassword()).thenReturn(false);

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(response, never()).sendError(
                anyInt(),
                anyString()
        );
    }
}
