package com.macromate.backend.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // CSRF is enabled with a cookie-based token repository.
            // CookieCsrfTokenRepository.withHttpOnlyFalse() tells Spring to set the XSRF-TOKEN
            // cookie WITHOUT the HttpOnly flag — intentional, so the axios interceptor on the
            // frontend can read it and send it back as the X-XSRF-TOKEN header.
            // The JWT cookie is HttpOnly; the CSRF cookie is not. They serve different purposes.
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                // Register and login are called before the user has a session, so no
                // CSRF token cookie exists yet. Exempting them prevents a chicken-and-egg
                // problem where registration would require a token it can't yet have.
                .ignoringRequestMatchers("/api/auth/register", "/api/auth/login")
            )
            // Wire up the CorsConfigurationSource bean below so Spring enforces our
            // CORS policy on every request instead of blocking all cross-origin calls.
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Register and login are fully public — no token exists yet.
                // Logout is also public so a user with an expired token can still
                // clear their cookie without getting a 401 back.
                // /api/auth/me is intentionally NOT listed here — it falls through
                // to anyRequest().authenticated(), which is what forces a valid JWT.
                .requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/logout").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Tells Spring which origins, methods, and headers are allowed for cross-origin requests.
    // allowCredentials(true) is required — without it the browser refuses to send the jwt
    // cookie on cross-origin requests no matter what other headers are set.
    // Note: allowedOrigins cannot be "*" when allowCredentials is true; browsers reject that.
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // Only the Vite dev server origin is allowed; lock this down further in production
        config.setAllowedOrigins(List.of("http://localhost:5173"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        // OPTIONS is included so the browser's CORS preflight check passes before
        // the real request is sent
        config.setAllowedHeaders(List.of("*"));
        // Must be true so the browser actually sends the jwt cookie cross-origin
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // Apply this policy to every path
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    // Prevents Spring Boot's UserDetailsServiceAutoConfiguration from kicking in
    // and generating a random password on startup. JWT auth doesn't use UserDetailsService,
    // but the bean must be present to satisfy the auto-config condition check.
    @Bean
    public UserDetailsService userDetailsService() {
        return new InMemoryUserDetailsManager();
    }
}
