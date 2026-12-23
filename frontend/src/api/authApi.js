import axios from 'axios';
import Cookies from 'js-cookie';

// Create a dedicated axios instance instead of using the global axios.
// withCredentials: true is the critical flag here — without it, the browser
// will NOT send cookies on cross-origin requests (or even same-origin requests
// that go through the Vite proxy). This one line is what makes the jwt HttpOnly
// cookie and the XSRF-TOKEN cookie travel with every request.
const api = axios.create({ withCredentials: true });

// An interceptor is a function that runs before every request is dispatched.
// Think of it like a middleware for outgoing HTTP calls — the perfect place to
// attach auth-related headers without repeating yourself in every call site.
//
// CSRF defence: Spring Security sets a readable cookie called XSRF-TOKEN.
// On every mutating request (POST, PUT, DELETE) we read that cookie value and
// echo it back as the X-XSRF-TOKEN header. The backend checks that the header
// matches the cookie. An attacker's malicious page cannot read the XSRF-TOKEN
// cookie (blocked by the browser's same-origin policy), so it cannot forge
// the header, and the backend rejects the request with 403.
//
// GET requests are excluded because they should be idempotent (no state change),
// so CSRF protection is not required for them.
api.interceptors.request.use(config => {
  const csrfToken = Cookies.get('XSRF-TOKEN');
  if (csrfToken && ['post', 'put', 'delete'].includes(config.method)) {
    config.headers['X-XSRF-TOKEN'] = csrfToken;
  }
  return config;
});

// No baseURL is set on the axios instance. The Vite dev-server proxy (vite.config.js)
// forwards any request starting with /api to localhost:8080. So when this code
// calls api.post('/api/auth/login', ...), the browser sends it to
// localhost:5173/api/auth/login, the proxy rewrites it to localhost:8080/api/auth/login,
// and the backend sees a same-host request. This avoids complex CORS pre-flight
// handling during development while keeping the production URL paths identical.

// Registers a new user. Returns the user's name as a plain string in the response body.
// The backend also sets the jwt HttpOnly cookie in the Set-Cookie response header.
export const register = (name, email, password) =>
  api.post('/api/auth/register', { name, email, password });

// Logs in an existing user. Same cookie + body behaviour as register.
export const login = (email, password) =>
  api.post('/api/auth/login', { email, password });

// Logs out by telling the backend to clear the jwt cookie (Max-Age=0).
// After this call the browser no longer holds a valid session cookie.
export const logout = () =>
  api.post('/api/auth/logout');

// Checks whether the current browser session is authenticated.
// The backend reads the jwt cookie, validates it, and returns the user's name as a plain string.
// Returns 401 if the cookie is absent or expired — used on app load to restore state.
export const getMe = () =>
  api.get('/api/auth/me');
