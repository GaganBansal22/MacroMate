# Design Document — Frontend Auth UI

## Overview

A React + Vite frontend in a new `frontend/` workspace folder, backed by
changes to the existing Spring Boot backend. The goal is to verify the auth
controllers end-to-end using the production-correct token storage approach:
an **HttpOnly cookie** set by the backend, never accessible to JavaScript.

No dashboard data, no user profile, no styling framework — just enough to
exercise the full register → login → protected home → logout → session
persistence flow.

## Key Decisions

| Decision | Choice | Reason |
|---|---|---|
| Framework | React + Vite | Fast dev server, minimal config |
| Language | JavaScript | Lower barrier at this learning stage |
| Styling | Plain CSS modules | No extra dependency; keeps focus on the auth logic |
| Token transport | HttpOnly cookie set by the backend | JWT is invisible to JS — eliminates XSS token theft |
| CSRF protection | Spring Security `CookieCsrfTokenRepository` | Standard Spring mechanism; CSRF token readable by JS, JWT cookie is not |
| Auth state (React) | React Context holding `{ name, email }` only | No token in JS memory at all; session validity is determined by the backend cookie |
| Session restore | `GET /api/auth/me` on app load | Cookie survives a reload; hitting `/me` tells React whether the session is still live |
| Routing | React Router v7 | Standard; supports protected routes |
| HTTP client | axios with `withCredentials: true` | Sends cookies cross-origin in dev; interceptor attaches `X-XSRF-TOKEN` header automatically |
| API proxy | Vite `proxy` config | Forwards `/api/**` to Spring Boot on `:8080`; avoids cross-origin cookie issues in dev |

---

## Cookie Auth — How It Works

This is worth understanding step by step because it differs from the
"put the token in a header" approach you've seen before.

### Why HttpOnly?
A regular cookie can be read by any JavaScript running on the page — meaning
an XSS vulnerability (injected script) can steal the token. An `HttpOnly`
cookie is transmitted by the browser on every request but is completely
invisible to JavaScript. No JS code, including your own, can read it.

### The CSRF trade-off
Because the browser sends cookies automatically, an attacker can craft a
malicious page that makes your browser fire a request to MacroMate while
logged in — a **Cross-Site Request Forgery** attack. The defence is a
**CSRF token**: a random value the server puts in a *readable* cookie
(`XSRF-TOKEN`). Your frontend reads that value and sends it back as an HTTP
header (`X-XSRF-TOKEN`) on every mutating request (POST, PUT, DELETE). The
backend verifies the header matches the cookie. An attacker's page cannot
read the CSRF cookie (same-origin policy), so it cannot forge the header.

Spring Security's `CookieCsrfTokenRepository.withHttpOnlyFalse()` does all
the server-side work. Axios handles the client side automatically when you
configure it correctly.

### Session persistence without localStorage
On a page reload, React state is gone. The JWT cookie is still there in the
browser. The app calls `GET /api/auth/me` on mount — a protected endpoint
that the JWT cookie authorises. If the cookie is valid the backend returns
`{ name, email }` and the React Context is repopulated. If the cookie is
expired or absent, the backend returns 401 and the user is sent to `/`.

---

## Backend Changes

### 1. `AuthController` — new behaviour

```
POST /api/auth/register   — same body, but response changes:
  Sets header:  Set-Cookie: jwt=<token>; HttpOnly; Secure; SameSite=Strict; Path=/
  Body:         { email, name }   (token removed)

POST /api/auth/login      — same body, same cookie behaviour
  Body:         { email, name }

POST /api/auth/logout     — NEW endpoint
  Clears the jwt cookie (Max-Age=0)
  Returns 200

GET  /api/auth/me         — NEW endpoint (requires valid jwt cookie)
  Returns { email, name } for the authenticated user
  Returns 401 if cookie is absent or invalid
```

The logout and me endpoints are added to `AuthController`; `AuthService`
gets matching `logout` (cookie clearing logic stays in the controller) and
`getCurrentUser(String userId)` methods.

### 2. `AuthResponse` DTO

Remove the `token` field. Only `name` and `email` are returned in the body.

```java
public class AuthResponse {
    private String email;
    private String name;
}
```

### 3. `JwtAuthFilter` — read from cookie, not header

Replace the `Authorization` header extraction with cookie extraction:

```java
// Before
String authHeader = request.getHeader("Authorization");
String token = authHeader.substring(7);

// After
Cookie[] cookies = request.getCookies();
String token = Arrays.stream(cookies)
    .filter(c -> "jwt".equals(c.getName()))
    .map(Cookie::getValue)
    .findFirst()
    .orElse(null);
```

The rest of the filter (validate, extract userId, populate SecurityContext)
is unchanged.

### 4. `SecurityConfig` — CORS + CSRF

Currently both are disabled. With cookie auth we need both enabled:

**CORS** must be configured so the browser allows the React dev server
(`http://localhost:5173`) to send credentialed requests to the backend
(`http://localhost:8080`). `allowCredentials(true)` is required for cookies
to be sent cross-origin.

**CSRF** switches from disabled to `CookieCsrfTokenRepository.withHttpOnlyFalse()`.
The `/api/auth/**` public routes are CSRF-exempt (unauthenticated requests
cannot be forged). All other mutating routes require the `X-XSRF-TOKEN` header.

```java
http
    .cors(cors -> cors.configurationSource(corsConfigurationSource()))
    .csrf(csrf -> csrf
        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
        .ignoringRequestMatchers("/api/auth/register", "/api/auth/login")
    )
    .sessionManagement(...)   // unchanged — still STATELESS
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/**").permitAll()
        .anyRequest().authenticated()
    )
    .addFilterBefore(jwtAuthFilter, ...);
```

CORS bean:
```java
@Bean
CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of("http://localhost:5173"));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("*"));
    config.setAllowCredentials(true);  // required for cookies
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
}
```

### 5. Cookie configuration in `application.properties`

```properties
# Cookie settings — override in production
cookie.secure=false          # set true when serving over HTTPS
cookie.same-site=Strict
cookie.max-age-seconds=${JWT_EXPIRATION_MS:86400000}
```

`Secure=true` requires HTTPS. In local dev with HTTP it must be `false`,
otherwise the browser silently drops the cookie and nothing works.

---

## Architecture

### Frontend file structure

```
frontend/
├── src/
│   ├── api/
│   │   └── authApi.js          — axios instance (withCredentials, CSRF interceptor)
│   ├── context/
│   │   └── AuthContext.jsx     — holds { name, email } only; no token
│   ├── pages/
│   │   ├── AuthPage.jsx        — Login / Register tab page at /
│   │   └── HomePage.jsx        — protected page at /home
│   ├── components/
│   │   ├── LoginForm.jsx
│   │   ├── RegisterForm.jsx
│   │   └── ProtectedRoute.jsx
│   ├── App.jsx
│   └── main.jsx
├── index.html
├── vite.config.js
└── package.json
```

### Request flow

```
Browser
  │
  ├─ App mount → GET /api/auth/me
  │               ├─ 200 { name, email } → populate AuthContext → show /home
  │               └─ 401 → AuthContext stays empty → redirect from /home to /
  │
  ├─ /          → AuthPage  (public)
  │    ├─ LoginForm    → POST /api/auth/login    (cookie set by backend)
  │    └─ RegisterForm → POST /api/auth/register (cookie set by backend)
  │               both → 200/201 { name, email } → populate AuthContext → /home
  │
  └─ /home      → ProtectedRoute
                     has user in Context → HomePage
                     no user            → <Navigate to="/" />
                     Logout button      → POST /api/auth/logout → clear Context → /
```

---

## Components and Interfaces

### `AuthContext`
Holds `{ user }` where `user` is `{ name, email }` or `null`.
Exposes `setUser(data)` and `clearUser()`.
On mount, calls `GET /api/auth/me`; sets `loading = true` until the response
arrives so `ProtectedRoute` doesn't flash a redirect before the check completes.

```js
// Context value shape
{
  user: { name: "Alice", email: "alice@example.com" } | null,
  loading: boolean,
  setUser: (data) => void,
  clearUser: () => void
}
```

### `ProtectedRoute`
While `loading` is `true`, renders nothing (or a spinner).
Once loading is `false`, renders the child if `user` is set, otherwise
`<Navigate to="/" />`.

### `authApi.js`
Axios instance with:
- `baseURL` left empty (Vite proxy handles routing)
- `withCredentials: true` — sends cookies on every request
- Request interceptor — reads `XSRF-TOKEN` cookie and attaches it as the
  `X-XSRF-TOKEN` header on POST/PUT/DELETE requests

```js
import axios from 'axios';
import Cookies from 'js-cookie';  // tiny helper to read cookies in JS

const api = axios.create({ withCredentials: true });

api.interceptors.request.use(config => {
  const csrfToken = Cookies.get('XSRF-TOKEN');
  if (csrfToken && ['post','put','delete'].includes(config.method)) {
    config.headers['X-XSRF-TOKEN'] = csrfToken;
  }
  return config;
});

export const register = (name, email, password) =>
  api.post('/api/auth/register', { name, email, password });

export const login = (email, password) =>
  api.post('/api/auth/login', { email, password });

export const logout = () =>
  api.post('/api/auth/logout');

export const getMe = () =>
  api.get('/api/auth/me');
```

> `js-cookie` is added as a dependency (`npm install js-cookie`) — it's the
> simplest way to read the `XSRF-TOKEN` cookie that Spring sets.

### `LoginForm` / `RegisterForm`
Unchanged from original design except:
- No localStorage writes
- Call `setUser(response.data)` instead of `login({ token, ... })`

### `HomePage`
Unchanged — reads `user.name` from Context.
Logout button calls `logout()` from `authApi.js`, then `clearUser()`, then
navigates to `/`.

---

## Data Models

### Auth API — updated request / response

```
POST /api/auth/register
  Body:    { name, email, password }
  201:     { email, name }              ← token no longer in body
  Cookie:  Set-Cookie: jwt=<token>; HttpOnly; Secure; SameSite=Strict; Path=/
  400/409: { status, message, timestamp }

POST /api/auth/login
  Body:    { email, password }
  200:     { email, name }
  Cookie:  Set-Cookie: jwt=<token>; HttpOnly; Secure; SameSite=Strict; Path=/
  400/401: { status, message, timestamp }

POST /api/auth/logout
  200:     (empty body)
  Cookie:  Set-Cookie: jwt=; Max-Age=0; HttpOnly; Path=/   ← clears the cookie

GET /api/auth/me
  200:     { email, name }
  401:     { status, message, timestamp }
```

---

## Error Handling

- Network errors: axios throws; catch block shows "Something went wrong. Try again."
- 4xx responses: axios throws; catch block reads `error.response.data.message`
  and displays it inline below the form.
- If `GET /api/auth/me` returns 401 on mount, the app silently treats the user
  as unauthenticated — no error message shown.

---

## Vite Proxy Config

```js
// vite.config.js
server: {
  proxy: {
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true,
      secure: false
    }
  }
}
```

With the proxy in place, the browser sees all requests as same-origin
(`localhost:5173`), so cookies are sent without any CORS complications during
development. The backend CORS config still needs to allow `localhost:5173`
because the `Origin` header is set to the frontend origin even through a proxy.

---

## Testing Strategy

Manual smoke-test against both servers running simultaneously:

1. Register a new user → expect redirect to `/home` with name displayed.
2. Reload the page → expect to stay on `/home` (cookie + `/me` endpoint restores session).
3. Log out → expect redirect to `/`.
4. Navigate directly to `/home` without a cookie → expect redirect to `/`.
5. Register with the same email again → expect 409 error displayed inline.
6. Log in with wrong password → expect 401 error displayed inline.
7. Open browser DevTools → Application → Cookies: confirm `jwt` cookie has `HttpOnly` flag set and is not readable via `document.cookie` in the console.
8. Confirm `XSRF-TOKEN` cookie is present and readable via `document.cookie` (it must be readable for the interceptor to work).

---

## Correctness Properties

This feature is UI + side-effect-only: it renders forms, calls the backend over
HTTP, and delegates all token storage to the browser cookie jar. Property-based
tests are not suitable here — correctness is verified by the manual smoke-test
checklist in the Testing Strategy section above.
