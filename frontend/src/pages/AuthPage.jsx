import { useState } from 'react';
import LoginForm from '../components/LoginForm';
import RegisterForm from '../components/RegisterForm';

// AuthPage is the public landing page at "/".
// It shows two tabs — Login and Register — and renders the appropriate form.
function AuthPage() {
  // 'login' or 'register' — which tab is active. Defaults to login.
  const [activeTab, setActiveTab] = useState('login');

  return (
    <div className="auth-page">
      <h1>MacroMate</h1>

      {/* Tab switcher — clicking a tab updates activeTab state */}
      <div className="tab-bar">
        <button
          onClick={() => setActiveTab('login')}
          className={activeTab === 'login' ? 'active' : ''}
        >
          Login
        </button>
        <button
          onClick={() => setActiveTab('register')}
          className={activeTab === 'register' ? 'active' : ''}
        >
          Register
        </button>
      </div>

      {/* Conditionally render the right form based on the active tab */}
      {activeTab === 'login' ? <LoginForm /> : <RegisterForm />}
    </div>
  );
}

export default AuthPage;
