package com.macromate.backend.controller;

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

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    private final JwtService jwtService;

    // Reads jwt.expiration.ms from application.properties, which pulls from .env
    // The token and the cookie should expire at the same time
    @Value("${jwt.expiration.ms}")
    private long jwtExpirationMs;

    // false in local (HTTP), true in prod (HTTPS) — set via application-{profile}.properties
    @Value("${cookie.secure}")
    private boolean cookieSecure;

    @PostMapping("/register")
    public ResponseEntity<String> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletResponse httpServletResponse   // Spring injects this automatically
    ) {
        User user = authService.registerUser(request);

        String token = jwtService.generateToken(user.getId());

        // Build the cookie and attach it to the response — token stays out of the body
        attachJwtCookie(token, httpServletResponse);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(user.getName());
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse httpServletResponse   // Spring injects this automatically
    ) {
        User user = authService.loginUser(request);

        String token = jwtService.generateToken(user.getId());

        attachJwtCookie(token, httpServletResponse);

        return ResponseEntity.ok(user.getName());
    }

    // Spring injects the Authentication object from the SecurityContext directly into
    // the method parameter — a convenient shortcut over calling
    // SecurityContextHolder.getContext().getAuthentication() manually.
    //
    // JwtAuthFilter stores the full User document as the principal, so we already
    // have the name in memory — no database round-trip needed.
    @GetMapping("/me")
    public ResponseEntity<String> getCurrentUser(Authentication authentication) {
        // The principal is the full User object stored by JwtAuthFilter —
        // cast it and read the name directly, no DB call required
        User principal = (User) authentication.getPrincipal();
        return ResponseEntity.ok(principal.getName());
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    // Extracted from register and login to avoid duplicating the cookie config.
    // Both handlers use identical cookie attributes, so one place to change means
    // one place to get right (e.g. flipping secure to true for production).
    private void attachJwtCookie(String token, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("MacroMate", token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Strict")
                .path("/")
                .maxAge(jwtExpirationMs / 1000)
                .build();

        // addHeader (not setHeader) so we don't overwrite other Set-Cookie entries
        response.addHeader("Set-Cookie", cookie.toString());
    }
}
