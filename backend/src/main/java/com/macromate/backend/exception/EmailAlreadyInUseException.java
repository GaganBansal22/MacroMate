package com.macromate.backend.exception;

// Thrown when a registration attempt uses an email address that already exists.
//
// Why extend RuntimeException and not Exception?
// RuntimeException is "unchecked" — you don't have to declare it in method signatures
// with `throws`, which keeps service and controller code clean. Spring's exception
// handling works with both, but unchecked exceptions are the convention in Spring apps.
public class EmailAlreadyInUseException extends RuntimeException {

    public EmailAlreadyInUseException(String email) {
        // Pass a human-readable message up to RuntimeException.
        // The GlobalExceptionHandler will extract this message for the response.
        super("Email already in use: " + email);
    }
}
