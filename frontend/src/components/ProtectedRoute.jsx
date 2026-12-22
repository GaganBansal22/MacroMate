import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

// ProtectedRoute wraps a component and enforces authentication.
// It checks the AuthContext: if loading, wait; if no user, redirect to /; otherwise render.
function ProtectedRoute({ children }) {
  const { user, loading } = useAuth();

  // Still checking the session (waiting for /me response on mount)
  // Render nothing to avoid a flash-redirect to / before we know if the user is logged in
  if (loading) return null;

  // Session check done. No user = redirect to login page.
  // `replace` overwrites the history entry instead of pushing a new one,
  // so the browser Back button doesn't loop the user back into another redirect.
  if (!user) return <Navigate to="/" replace />;

  // User is authenticated — render the wrapped component (e.g. <HomePage />)
  return children;
}

export default ProtectedRoute;
