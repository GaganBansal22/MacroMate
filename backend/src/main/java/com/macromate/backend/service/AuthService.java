package com.macromate.backend.service;

import com.macromate.backend.dto.AuthResponse;
import com.macromate.backend.dto.LoginRequest;
import com.macromate.backend.dto.RegisterRequest;
import com.macromate.backend.exception.EmailAlreadyInUseException;
import com.macromate.backend.exception.InvalidCredentialsException;
import com.macromate.backend.exception.ResourceNotFoundException;
import com.macromate.backend.model.User;
import com.macromate.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor  // Lombok: generates a constructor for all final fields (cleaner than @Autowired)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;  // Provided by SecurityConfig (BCrypt)

    // Returns the saved User entity so the controller can generate a token
    // and place it in an HttpOnly cookie — the token never touches the response body
    public User registerUser(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            // Throws our custom exception — GlobalExceptionHandler maps this to 409 Conflict
            throw new EmailAlreadyInUseException(request.getEmail());
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))  // Hash the password
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        // save() populates the auto-generated MongoDB _id, which we need for the JWT subject
        return userRepository.save(user);
    }

    // Kept for backward compatibility — delegates to registerUser
    public AuthResponse register(RegisterRequest request) {
        User user = registerUser(request);
        return new AuthResponse(user.getEmail(), user.getName());
    }

    // Returns the User entity so the controller can generate a token and set the cookie
    public User loginUser(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                // InvalidCredentialsException gives the same message whether the email
                // doesn't exist or the password is wrong — intentional security decision
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }

        return user;
    }

    // Kept for backward compatibility — delegates to loginUser
    public AuthResponse login(LoginRequest request) {
        User user = loginUser(request);
        return new AuthResponse(user.getEmail(), user.getName());
    }

    // Called by GET /api/auth/me after JwtAuthFilter has already validated the token.
    // The filter stores the full User document as the SecurityContext principal, so
    // the controller extracts the user ID from there and passes it in here.
    // Throws ResourceNotFoundException if the ID no longer exists in the database
    // (edge case: user was deleted after their token was issued).
    public AuthResponse getCurrentUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        return new AuthResponse(user.getEmail(), user.getName());
    }
}
