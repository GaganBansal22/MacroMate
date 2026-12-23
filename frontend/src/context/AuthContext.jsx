import { createContext, useContext, useState, useEffect } from 'react';
import { getMe } from '../api/authApi';

// AuthContext holds the current user (name) and a loading flag.
// No token ever lives in here — the JWT is in an HttpOnly cookie, invisible to JS.
const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  // user is null when logged out, { name } when logged in
  const [user, setUserState] = useState(null);
  // loading starts true so ProtectedRoute waits for the /me check before deciding
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    // On every page load/refresh, ask the backend if there's a valid session.
    // The jwt cookie is sent automatically by the browser — we don't touch it here.
    getMe()
      .then(response => {
        // Backend returns the name as a plain string — wrap it into an object
        // so the rest of the app can consistently read user.name
        setUserState({ name: response.data });
      })
      .catch(() => {
        // 401 = no session. Silently leave user as null — no error message needed.
        setUserState(null);
      })
      .finally(() => {
        // Whether the check succeeded or failed, loading is done.
        setLoading(false);
      });
  }, []); // empty deps = run once on mount only

  // Called after login or register succeeds — wraps the name string into { name }
  // so components can read user.name consistently
  const setUser = (name) => setUserState({ name });

  // Called after logout succeeds — wipes user, triggering ProtectedRoute to redirect
  const clearUser = () => setUserState(null);

  return (
    <AuthContext.Provider value={{ user, loading, setUser, clearUser }}>
      {children}
    </AuthContext.Provider>
  );
}

// Custom hook — components call useAuth() instead of useContext(AuthContext) directly.
// This also gives a nicer import: import { useAuth } from '../context/AuthContext'
export function useAuth() {
  return useContext(AuthContext);
}
