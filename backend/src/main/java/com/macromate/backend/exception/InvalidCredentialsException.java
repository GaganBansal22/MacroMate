package com.macromate.backend.exception;

// Thrown when a login attempt fails — wrong email or wrong password.
//
// The message deliberately does NOT say which one is wrong.
// This is a security decision: if you said "email not found" vs "wrong password",
// an attacker could use the difference to discover which emails have accounts.
// A single vague message prevents that — this is called "account enumeration prevention".
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
