import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { register } from '../api/authApi';
import { useAuth } from '../context/AuthContext';

function RegisterForm() {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const { setUser } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    // Client-side validation: check password length before hitting the network.
    // Requirement 2.4: "Frontend SHALL display an inline validation error before submitting"
    if (password.length < 8) {
      setError('Password must be at least 8 characters.');
      return;   // stop here — don't send the request
    }

    try {
      const response = await register(name, email, password);
      // Backend returns the name as a plain string; JWT is in the HttpOnly cookie
      setUser(response.data);
      navigate('/home');
    } catch (err) {
      // 4xx responses: show the backend's message inline
      const message = err.response?.data?.message || 'Something went wrong. Try again.';
      setError(message);
    }
  };

  return (
    <form onSubmit={handleSubmit}>
      <div>
        <label htmlFor="reg-name">Name</label>
        <input
          id="reg-name"
          type="text"
          value={name}
          onChange={e => setName(e.target.value)}
          required
        />
      </div>
      <div>
        <label htmlFor="reg-email">Email</label>
        <input
          id="reg-email"
          type="email"
          value={email}
          onChange={e => setEmail(e.target.value)}
          required
        />
      </div>
      <div>
        <label htmlFor="reg-password">Password</label>
        <input
          id="reg-password"
          type="password"
          value={password}
          onChange={e => setPassword(e.target.value)}
          required
        />
      </div>
      {error && <p className="error">{error}</p>}
      <button type="submit">Register</button>
    </form>
  );
}

export default RegisterForm;
