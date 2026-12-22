# Implementation Plan: Frontend Auth UI

## Overview

Two parallel workstreams: (A) backend changes to issue and validate JWT cookies
with CSRF protection, and (B) a new React + Vite frontend that relies on those
cookies. Both must be complete before the smoke-test checkpoint.

## Tasks

- [x] 1. Backend — update `AuthResponse` DTO
  - [x] 1.1 Remove the `token` field from `AuthResponse`; keep only `name` and `email`
    _Requirements: 2.2, 3.2_

- [x] 2. Backend — cookie-based token issuance in `AuthController`
  - [x] 2.1 In the `register` handler, build a `ResponseCookie` named `jwt` with `HttpOnly`, `Secure=false` (dev), `SameSite=Strict`, `Path=/`, and `Max-Age` from `jwt.expiration.ms`; add it to the response via `HttpServletResponse.addHeader("Set-Cookie", ...)`; return `AuthResponse` body without the token
    _Requirements: 2.2_
  - [x] 2.2 Apply the same cookie logic to the `login` handler
    _Requirements: 3.2_
  - [x] 2.3 Add `POST /api/auth/logout` handler: build a `ResponseCookie` with `Max-Age=0` to clear the `jwt` cookie; return 200
    _Requirements: 4.3, 4.4_
  - [x] 2.4 Add `GET /api/auth/me` handler: read the authenticated principal from `SecurityContextHolder`, return `AuthResponse` body with `name` and `email`; Spring Security will return 401 automatically if the cookie is absent or invalid
    _Requirements: 5.2_

- [x] 3. Backend — update `JwtAuthFilter` to read from cookie
  - [x] 3.1 Replace the `Authorization` header extraction with cookie extraction: iterate `request.getCookies()`, find the cookie named `jwt`, and use its value as the token; skip the filter if no such cookie exists
    _Requirements: 2.2, 3.2, 5.2_

- [x] 4. Backend — configure CORS and CSRF in `SecurityConfig`
  - [x] 4.1 Add a `CorsConfigurationSource` bean: allow origin `http://localhost:5173`, all standard methods, all headers, and `allowCredentials(true)`
    _Requirements: 6.1, 6.2_
  - [x] 4.2 Replace `.cors(AbstractHttpConfigurer::disable)` with `.cors(cors -> cors.configurationSource(corsConfigurationSource()))`
    _Requirements: 6.1_
  - [x] 4.3 Replace `.csrf(AbstractHttpConfigurer::disable)` with `CookieCsrfTokenRepository.withHttpOnlyFalse()` and add `.ignoringRequestMatchers("/api/auth/register", "/api/auth/login")`
    _Requirements: 6.1, 6.3, 6.4_
  - [x] 4.4 Add `/api/auth/logout` and `/api/auth/me` to the `permitAll` / `authenticated` rules respectively
    _Requirements: 4.4, 5.2_

- [x] 5. Frontend — scaffold React + Vite project
  - [x] 5.1 Run `npm create vite@latest frontend -- --template react` at the workspace root
    _Requirements: 1.1_
  - [x] 5.2 Install dependencies: `react-router-dom`, `axios`, `js-cookie`
    _Requirements: 1.1, 6.2_
  - [x] 5.3 Configure the Vite dev-server proxy in `vite.config.js`: `/api` → `http://localhost:8080` with `changeOrigin: true`
    _Requirements: 2.1, 3.1, 5.1_
  - [x] 5.4 Delete Vite boilerplate (default `App.css` contents, logo assets, counter component)

- [x] 6. Frontend — Auth API layer
  - [x] 6.1 Create `src/api/authApi.js`: axios instance with `withCredentials: true`; request interceptor reads `XSRF-TOKEN` cookie via `js-cookie` and sets `X-XSRF-TOKEN` header on POST/PUT/DELETE; export `register`, `login`, `logout`, `getMe` functions
    _Requirements: 2.1, 3.1, 4.3, 5.1, 6.2_

- [x] 7. Frontend — Auth Context and session restore
  - [x] 7.1 Create `src/context/AuthContext.jsx`; state shape: `{ user: null | { name, email }, loading: true }`; on mount call `getMe()` — on success set `user`, on 401 leave `user` as null; in both cases set `loading = false`
    _Requirements: 5.1, 5.3, 5.4_
  - [x] 7.2 Implement `setUser(data)` to populate user after login/register
    _Requirements: 2.3, 3.3_
  - [x] 7.3 Implement `clearUser()` to null out user after logout
    _Requirements: 4.3_
  - [x] 7.4 Wrap `<App>` in `<AuthProvider>` inside `main.jsx`
    _Requirements: 5.1_

- [x] 8. Frontend — routing and protected route
  - [x] 8.1 Set up `BrowserRouter` with two routes in `App.jsx`: `/` → `AuthPage`, `/home` → `ProtectedRoute` wrapping `HomePage`
    _Requirements: 1.1, 4.1, 4.2_
  - [x] 8.2 Create `src/components/ProtectedRoute.jsx`: while `loading` is `true` render nothing; once `false`, render child if `user` is set, otherwise `<Navigate to="/" />`
    _Requirements: 4.2, 5.3, 5.4_

- [x] 9. Frontend — Auth Page and forms
  - [x] 9.1 Create `src/pages/AuthPage.jsx` with a tab switcher defaulting to Login
    _Requirements: 1.1, 1.2, 1.3_
  - [x] 9.2 Create `src/components/LoginForm.jsx`: on submit call `login()`, then `setUser(response.data)`, navigate to `/home`; display `error.response.data.message` on failure
    _Requirements: 3.1, 3.3, 3.4_
  - [x] 9.3 Create `src/components/RegisterForm.jsx`: validate password ≥ 8 chars before submit; on success call `register()`, then `setUser(response.data)`, navigate to `/home`; display error on failure
    _Requirements: 2.1, 2.3, 2.4, 2.5_

- [x] 10. Frontend — Home Page
  - [x] 10.1 Create `src/pages/HomePage.jsx` displaying "Welcome, {name}" from Auth Context and a Logout button
    _Requirements: 4.1_
  - [x] 10.2 Logout button: call `logout()`, then `clearUser()`, navigate to `/`
    _Requirements: 4.3_

- [x] 11. Smoke-test checkpoint
  - [x] 11.1 Start backend (`mvnw spring-boot:run`) and frontend (`npm run dev`) simultaneously
  - [x] 11.2 Manually run all eight scenarios from the design Testing Strategy; verify the `jwt` cookie has the `HttpOnly` flag in DevTools and that `document.cookie` does not expose it; verify `XSRF-TOKEN` is present and readable
    _Requirements: 2.2, 2.3, 2.4, 2.5, 3.2, 3.3, 3.4, 4.1, 4.2, 4.3, 4.4, 5.1, 5.2, 5.3, 5.4, 6.1, 6.2, 6.3, 6.4_

## Notes

- Tasks 1–4 are backend only. Tasks 5–10 are frontend only. They can be developed in parallel once the API contract (data models in design.md) is agreed.
- `Secure=false` on the cookie is intentional for local HTTP dev. Set it to `true` in production when HTTPS is in place.
- The Vite proxy makes the browser believe all requests are same-origin, but the backend CORS config still needs `localhost:5173` because the browser sends the `Origin` header even through a proxy.
- Task 11 is a manual checkpoint — no code, just run and verify.

---

## Task Dependency Graph

```json
{
  "waves": [
    { "id": 0, "tasks": ["1.1", "5.1", "5.2", "5.3", "5.4"] },
    { "id": 1, "tasks": ["2.1", "2.2", "2.3", "2.4", "3.1", "6.1"] },
    { "id": 2, "tasks": ["4.1", "4.2", "4.3", "4.4", "7.1", "7.2", "7.3", "7.4"] },
    { "id": 3, "tasks": ["8.1", "8.2"] },
    { "id": 4, "tasks": ["9.1", "9.2", "9.3", "10.1", "10.2"] },
    { "id": 5, "tasks": ["11.1", "11.2"] }
  ]
}
```
