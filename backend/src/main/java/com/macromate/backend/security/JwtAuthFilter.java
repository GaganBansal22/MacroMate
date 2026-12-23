package com.macromate.backend.security;

import com.macromate.backend.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
// OncePerRequestFilter guarantees this runs exactly once per HTTP request
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        Cookie[] cookies = request.getCookies();

        // If the browser sent no cookies at all, skip — no JWT to validate
        if (cookies == null) {
            filterChain.doFilter(request, response);
            return;
        }

        // Find the cookie named "MacroMate"; returns null if not present
        String token = Arrays.stream(cookies)
                .filter(c -> "MacroMate".equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);

        // No jwt cookie present — skip; SecurityConfig will deny access to protected routes
        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!jwtService.isTokenValid(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        String userId = jwtService.extractUserId(token);

        // Only set authentication if not already set for this request
        if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            // Verify the user still exists in the database
            userRepository.findById(userId).ifPresent(dbUser -> {
                // Build a Spring Security authentication object
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                dbUser,       // principal — the full User object
                                null,         // credentials — null after authentication
                                List.of()     // authorities — empty for now, add roles later
                        );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // Store in SecurityContext so the rest of the app knows who is making the request
                SecurityContextHolder.getContext().setAuthentication(authentication);
            });
        }

        filterChain.doFilter(request, response);
    }
}
