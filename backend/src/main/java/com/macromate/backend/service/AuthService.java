package com.macromate.backend.service;

import com.macromate.backend.dto.LoginRequest;
import com.macromate.backend.dto.RegisterRequest;
import com.macromate.backend.exception.EmailAlreadyInUseException;
import com.macromate.backend.exception.InvalidCredentialsException;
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
}
