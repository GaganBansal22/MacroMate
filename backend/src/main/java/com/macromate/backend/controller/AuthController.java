package com.macromate.backend.controller;

import com.macromate.backend.dto.AuthResponse;
import com.macromate.backend.dto.LoginRequest;
import com.macromate.backend.dto.RegisterRequest;
import com.macromate.backend.model.User;
import com.macromate.backend.security.JwtService;
import com.macromate.backend.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController               // Combines @Controller + @ResponseBody (all methods return JSON)
@RequestMapping("/api/auth")  // All routes in this class are prefixed with /api/auth
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // JwtService lives in the security package — we inject it here so the
    // controller (not the service) owns the decision of where the token goes
    private final JwtService jwtService;

    // Reads jwt.expiration.ms from application.properties, which pulls from .env
    // The token and the cookie should expire at the same time
    @Value("${jwt.expiration.ms}")
    private long jwtExpirationMs;

    // POST /api/auth/register
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletResponse httpServletResponse   // Spring injects this automatically
    ) {
        // registerUser() returns the full User entity so we can get the MongoDB _id
        User user = authService.registerUser(request);

        // Generate the JWT — subject is the user's MongoDB _id, not the email,
        // so a future email change won't invalidate existing tokens
        String token = jwtService.generateToken(user.getId());

        // ResponseCookie is Spring's builder for Set-Cookie headers.
        // It correctly formats the header value including all cookie attributes.
        ResponseCookie cookie = ResponseCookie.from("jwt", token)
                .httpOnly(true)          // Not readable by JavaScript — prevents XSS token theft
                .secure(false)           // Must be false in local dev (HTTP); set true in prod (HTTPS)
                .sameSite("Strict")      // Cookie only sent on same-site requests — CSRF defence
                .path("/")               // Cookie is sent with every request to this domain
                .maxAge(jwtExpirationMs / 1000)  // Max-Age is in seconds; expirationMs is in ms
                .build();

        // addHeader (not setHeader) because the response may already have other Set-Cookie
        // entries and we don't want to overwrite them
        httpServletResponse.addHeader("Set-Cookie", cookie.toString());

        // Return only name + email — the token is in the cookie, never in the body
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new AuthResponse(user.getEmail(), user.getName()));
    }

    // POST /api/auth/login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse httpServletResponse   // Spring injects this automatically
    ) {
        // loginUser() returns the full User entity so we can generate a token here,
        // exactly the same way register does — the token never appears in the response body
        User user = authService.loginUser(request);

        String token = jwtService.generateToken(user.getId());

        // Identical cookie configuration to the register handler — same attributes,
        // same expiry, same name ("jwt"). The browser replaces any existing jwt cookie.
        ResponseCookie cookie = ResponseCookie.from("jwt", token)
                .httpOnly(true)          // Not readable by JavaScript — prevents XSS token theft
                .secure(false)           // Must be false in local dev (HTTP); set true in prod (HTTPS)
                .sameSite("Strict")      // Cookie only sent on same-site requests — CSRF defence
                .path("/")               // Cookie is sent with every request to this domain
                .maxAge(jwtExpirationMs / 1000)  // Max-Age is in seconds; expirationMs is in ms
                .build();

        httpServletResponse.addHeader("Set-Cookie", cookie.toString());

        // Return only name + email — the token is in the cookie, never in the body
        return ResponseEntity.ok(new AuthResponse(user.getEmail(), user.getName()));
    }

    // GET /api/auth/me — returns the authenticated user's name and email.
    //
    // This endpoint is protected — SecurityConfig requires authentication for anything
    // outside /api/auth/**... except that /api/auth/me IS under that prefix, so we
    // rely on JwtAuthFilter to validate the token and populate the SecurityContext.
    // If the cookie is absent or invalid the filter leaves the SecurityContext empty,
    // Spring Security sees no authentication, and returns 401 automatically.
    //
    // Spring injects the Authentication object from the SecurityContext directly into
    // the method parameter — a convenient shortcut over calling
    // SecurityContextHolder.getContext().getAuthentication() manually.
    //
    // JwtAuthFilter stores the full User document as the principal (not just the ID),
    // so we cast it and build AuthResponse without an extra database round-trip.
    // If the principal type ever changes, the ResourceNotFoundException in
    // authService.getCurrentUser() acts as a safety net.
    @GetMapping("/me")
    public ResponseEntity<AuthResponse> getCurrentUser(Authentication authentication) {
        // The principal is the User object stored by JwtAuthFilter
        User principal = (User) authentication.getPrincipal();

        // Delegate to the service using the user's MongoDB _id
        AuthResponse response = authService.getCurrentUser(principal.getId());
        return ResponseEntity.ok(response);
    }
}
