import { useNavigate } from 'react-router-dom';
import { logout } from '../api/authApi';
import { useAuth } from '../context/AuthContext';

// HomePage is the protected page at "/home".
// It's only reachable when ProtectedRoute confirms the user is authenticated.
function HomePage() {
  const { user, clearUser } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    try {
      // Tell the backend to clear the jwt cookie (Max-Age=0)
      await logout();
    } catch {
      // If logout request fails (e.g. network error), proceed anyway —
      // the user expects to be logged out, so we clear the client state regardless
    } finally {
      // Clear React Auth Context regardless of whether the backend call succeeded
      clearUser();
      navigate('/');
    }
  };

  return (
    <div className="home-page">
      {/* user.name comes from the backend via AuthContext */}
      <h1>Welcome, {user?.name}!</h1>
      <p>You're logged in as {user?.email}</p>
      <button onClick={handleLogout}>Logout</button>
    </div>
  );
}

export default HomePage;
