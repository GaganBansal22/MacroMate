# Requirements Document

## Introduction

A React + Vite frontend paired with backend changes to implement production-correct
JWT auth. The JWT is stored in an HttpOnly cookie set by the backend — invisible
to JavaScript and therefore not vulnerable to XSS token theft. CSRF protection is
added to cover the complementary attack surface that cookies introduce.

The goal of this phase is to verify the full auth flow end-to-end: register,
login, protected home page, logout, and session persistence across reloads.

## Glossary

| Term | Definition |
|---|---|
| System | The MacroMate application (React frontend + Spring Boot backend together) |
| Frontend | The React + Vite application in the `frontend/` workspace folder |
| Backend | The MacroMate Spring Boot API running at `http://localhost:8080` |
| Auth Page | The page at `/` that hosts the Login and Register forms |
| Home Page | The protected page at `/home` shown after successful authentication |
| JWT Cookie | An HttpOnly cookie named `jwt` set by the backend; carries the JSON Web Token |
| CSRF Token | A random value in a readable cookie (`XSRF-TOKEN`) that the frontend must echo as an HTTP header on mutating requests |
| Auth Context | React Context holding `{ name, email }` for the currently authenticated user; contains no token |
| Session | An active authentication state represented by a valid JWT Cookie in the browser |

---

## Requirements

### Requirement 1: Public Auth Page

**User Story:** As a visitor, I want a single page where I can choose to log in or register, so I can access my MacroMate account without navigating to separate URLs.

#### Acceptance Criteria

1.1 THE Frontend SHALL render the Auth Page at the `/` route with two tabs: **Login** and **Register**.

1.2 WHEN the user clicks the Register tab, THE Frontend SHALL display a form with **Name**, **Email**, and **Password** fields.

1.3 WHEN the user clicks the Login tab, THE Frontend SHALL display a form with **Email** and **Password** fields.

---

### Requirement 2: User Registration

**User Story:** As a new user, I want to register with my name, email, and password, so the backend creates my account, sets a secure session cookie, and takes me straight to the app.

#### Acceptance Criteria

2.1 WHEN the user submits the Register form, THE Frontend SHALL send a `POST /api/auth/register` request with `name`, `email`, and `password`.

2.2 WHEN the Backend receives a valid register request, THE Backend SHALL return a 201 response with `{ name, email }` in the body and set a `jwt` HttpOnly cookie.

2.3 WHEN the Backend returns a 201 response, THE Frontend SHALL populate Auth Context with `{ name, email }` and navigate to `/home`.

2.4 IF the password field contains fewer than 8 characters, THEN THE Frontend SHALL display an inline validation error before submitting the request.

2.5 IF the Backend returns a 4xx response, THEN THE Frontend SHALL display the `message` field from the error response inline below the form.

---

### Requirement 3: User Login

**User Story:** As a returning user, I want to log in with my email and password so the backend validates my credentials, sets a secure session cookie, and takes me to the app.

#### Acceptance Criteria

3.1 WHEN the user submits the Login form, THE Frontend SHALL send a `POST /api/auth/login` request with `email` and `password`.

3.2 WHEN the Backend receives valid login credentials, THE Backend SHALL return a 200 response with `{ name, email }` in the body and set a `jwt` HttpOnly cookie.

3.3 WHEN the Backend returns a 200 response, THE Frontend SHALL populate Auth Context with `{ name, email }` and navigate to `/home`.

3.4 IF the Backend returns a 4xx response, THEN THE Frontend SHALL display the `message` field from the error response inline below the form.

---

### Requirement 4: Protected Home Page

**User Story:** As an authenticated user, I want to land on a home page that recognises me, and be blocked from reaching it if I am not logged in.

#### Acceptance Criteria

4.1 WHILE Auth Context contains a user, THE Frontend SHALL render the Home Page at `/home` displaying the user's name.

4.2 WHEN an unauthenticated user navigates to `/home`, THE Frontend SHALL redirect them to `/`.

4.3 WHEN the user clicks **Logout** on the Home Page, THE Frontend SHALL send a `POST /api/auth/logout` request, clear Auth Context, and redirect to `/`.

4.4 WHEN the Backend receives a logout request, THE Backend SHALL respond with 200 and clear the `jwt` cookie by setting `Max-Age=0`.

---

### Requirement 5: Session Persistence

**User Story:** As an authenticated user, I want my session to survive a page reload, so I do not have to log in again every time I refresh the browser.

#### Acceptance Criteria

5.1 WHEN the Frontend application loads, THE Frontend SHALL send a `GET /api/auth/me` request to check whether a valid session exists.

5.2 WHEN the Backend receives a `GET /api/auth/me` request with a valid `jwt` cookie, THE Backend SHALL return 200 with `{ name, email }`.

5.3 WHEN the `GET /api/auth/me` response is 200, THE Frontend SHALL populate Auth Context and allow the user to reach `/home`.

5.4 IF the `GET /api/auth/me` response is 401, THEN THE Frontend SHALL leave Auth Context empty and redirect any navigation to `/home` back to `/`.

---

### Requirement 6: CSRF Protection

**User Story:** As a system operator, I want all mutating requests to include a CSRF token, so that cross-site request forgery attacks cannot exploit authenticated sessions.

#### Acceptance Criteria

6.1 THE Backend SHALL set an `XSRF-TOKEN` cookie that is readable by JavaScript on every response.

6.2 WHEN the Frontend sends a POST, PUT, or DELETE request, THE Frontend SHALL include the value of the `XSRF-TOKEN` cookie as the `X-XSRF-TOKEN` request header.

6.3 IF a mutating request arrives at the Backend without a valid `X-XSRF-TOKEN` header, THEN THE Backend SHALL reject it with a 403 response.

6.4 THE Backend SHALL exempt `POST /api/auth/register` and `POST /api/auth/login` from CSRF validation, as these endpoints are called before a session exists.
