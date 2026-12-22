package com.macromate.backend.exception;

import com.macromate.backend.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

// @RestControllerAdvice is like a "safety net" that sits across all controllers.
// Any exception that escapes a controller method gets caught here instead of
// reaching Spring's default error handler (which would return a 500).
//
// Think of it as a central post office for exceptions: every exception is routed
// here, sorted by type, and packaged into a proper HTTP response.
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Handles: registering with an email that's already taken → 409 Conflict
    @ExceptionHandler(EmailAlreadyInUseException.class)
    public ResponseEntity<ErrorResponse> handleEmailAlreadyInUse(EmailAlreadyInUseException ex) {
        // 409 Conflict is the correct status when a resource already exists
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage()));
    }

    // Handles: wrong email or password at login → 401 Unauthorized
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponse(HttpStatus.UNAUTHORIZED.value(), ex.getMessage()));
    }

    // Handles: requesting something that doesn't exist → 404 Not Found
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage()));
    }

    // Handles: @Valid validation failures on request bodies (e.g. blank email, short password)
    //
    // When @Valid fails, Spring throws MethodArgumentNotValidException, which contains
    // a list of FieldErrors — one per failing field. We collect them all into a single
    // comma-separated message so the client knows everything that's wrong at once,
    // rather than fixing one field and getting a new error.
    //
    // Example message: "email: Email must be valid, password: Password must be at least 8 characters"
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                // Each FieldError knows which field failed and what the constraint message was
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message));
    }

    // Catch-all: any exception we didn't anticipate → 500 Internal Server Error
    //
    // This prevents Spring from leaking stack traces or internal details to the client.
    // The generic message keeps the response shape consistent even for unexpected failures.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        "An unexpected error occurred"
                ));
    }
}
