# MacroMate — Project Context

## What is MacroMate?

MacroMate is a **nutrition tracking and macro management app**. Users log meals, track their daily macronutrient intake (protein, carbs, fat, calories), and work toward goals they set for themselves.

The name "MacroMate" combines "macros" (macronutrients) with "mate" (companion/helper) — it's a personal assistant for hitting nutrition goals.

## Why are we building it?

Two goals in parallel:
1. Build a genuinely useful full-stack product from scratch.
2. Use it as a learning project — the developer is actively learning backend development, Spring Boot, security, and software architecture concepts through hands-on building.

Every feature is an opportunity to understand *why* things are done a certain way, not just *how*.

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Java 17, Spring Boot 4.2 |
| Database | MongoDB Atlas (via Spring Data MongoDB) |
| Auth | JWT (jjwt 0.12.6), BCrypt password hashing |
| Utilities | Lombok (boilerplate reduction) |
| Build | Maven |
| Frontend | Not started yet |

## Architecture

Standard Spring Boot layered architecture:

```
HTTP Request
    ↓
Controller  (receives HTTP, delegates to service)
    ↓
Service     (business logic lives here)
    ↓
Repository  (MongoDB queries via Spring Data)
    ↓
MongoDB
```

Security filter chain sits in front of all of this:
```
HTTP Request → JwtAuthFilter → SecurityConfig rules → Controller
```

## Package Structure

```
com.macromate.backend
├── controller/     AuthController (POST /api/auth/register, /login)
├── dto/            AuthResponse, LoginRequest, RegisterRequest, ErrorResponse
├── exception/      GlobalExceptionHandler, EmailAlreadyInUseException,
│                   InvalidCredentialsException, ResourceNotFoundException
├── model/          User (MongoDB document)
├── repository/     UserRepository (Spring Data)
├── security/       JwtService, JwtAuthFilter, SecurityConfig
└── service/        AuthService
```

## Current State

**Completed: User Authentication**
- `POST /api/auth/register` — creates a user, returns a JWT
- `POST /api/auth/login` — verifies credentials, returns a JWT
- Passwords are BCrypt-hashed; never stored in plaintext
- JWT is signed with HMAC-SHA and carries the user's MongoDB `_id` as the subject
- `JwtAuthFilter` intercepts every request, validates the token, and loads the user into Spring's `SecurityContext`
- Routes under `/api/auth/**` are public; everything else requires a valid JWT

**Completed: Error Handling**
- `GlobalExceptionHandler` (`@RestControllerAdvice`) catches all exceptions before they reach the client
- `ErrorResponse` DTO gives every error a consistent JSON shape: `{ status, message, timestamp }`
- Custom exceptions: `EmailAlreadyInUseException` (409), `InvalidCredentialsException` (401), `ResourceNotFoundException` (404)
- Validation errors from `@Valid` are collected into a single comma-separated message (400)
- Catch-all handler prevents stack traces from leaking in unexpected failures (500)

**Configuration**
- Secrets (MongoDB URI, JWT secret, expiry) live in a `.env` file, loaded into `application.properties` via `${...}` placeholders
- `.env` is git-ignored; `.env.example` documents required keys

**Not started yet:**
- Meal / food logging
- Macro calculation
- Daily summaries / goals
- Frontend (React or similar — TBD)
- User profile management

## Keeping This File Current

**At the end of every session**, update this file to reflect what changed:
- Move completed items from "Not started yet" to the appropriate "Completed" section.
- Add new packages, files, or endpoints to the Package Structure.
- Record any new design decisions and the reasoning behind them.
- Note anything left half-done or deferred, so the next session picks up cleanly.

This file is the single source of truth for project state across sessions. Keep it accurate.

## Key Design Decisions

- **Stateless auth**: No server-side sessions. JWT carries identity; the server verifies the signature on every request.
- **Same error message for bad email vs bad password**: Prevents attackers from enumerating valid accounts.
- **User ID (not email) as JWT subject**: Decouples the token from mutable user data; email changes don't invalidate tokens.
- **Empty authorities list**: Roles/permissions are not implemented yet, but the structure is in place to add them.
- **Custom exceptions over generic ones**: Each domain failure has its own exception class. `GlobalExceptionHandler` maps them to HTTP statuses without any `if/else` guesswork in service code.
- **Consistent `ErrorResponse` shape**: Every error — validation, auth, not found, unexpected — returns the same `{ status, message, timestamp }` structure. Clients never have to handle different error formats.
