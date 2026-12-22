import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { login } from '../api/authApi';
import { useAuth } from '../context/AuthContext';

function LoginForm() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const { setUser } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();     // prevent browser's default form submission (page reload)
    setError('');           // clear any previous error before retrying

    try {
      const response = await login(email, password);
      // Backend returns { name, email } in the body; JWT is in the cookie (not here)
      setUser(response.data);
      navigate('/home');
    } catch (err) {
      // 4xx errors: axios throws; the backend sends { status, message, timestamp }
      // Show the backend's message inline — the same message for wrong email and wrong password
      // (intentional: prevents attackers from learning which one is wrong)
      const message = err.response?.data?.message || 'Something went wrong. Try again.';
      setError(message);
    }
  };

  return (
    <form onSubmit={handleSubmit}>
      <div>
        <label htmlFor="login-email">Email</label>
        <input
          id="login-email"
          type="email"
          value={email}
          onChange={e => setEmail(e.target.value)}
          required
        />
      </div>
      <div>
        <label htmlFor="login-password">Password</label>
        <input
          id="login-password"
          type="password"
          value={password}
          onChange={e => setPassword(e.target.value)}
          required
        />
      </div>
      {/* Error message shown inline below the form, only when non-empty */}
      {error && <p className="error">{error}</p>}
      <button type="submit">Log In</button>
    </form>
  );
}

export default LoginForm;
