import { BrowserRouter, Routes, Route } from 'react-router-dom';
import AuthPage from './pages/AuthPage';
import HomePage from './pages/HomePage';
import ProtectedRoute from './components/ProtectedRoute';

// App sets up the routing tree.
// BrowserRouter enables HTML5 history-based navigation (real URLs, not hash URLs).
function App() {
  return (
    <BrowserRouter>
      <Routes>
        {/* Public route — login/register tabs */}
        <Route path="/" element={<AuthPage />} />
        {/* Protected route — ProtectedRoute checks auth before rendering HomePage */}
        <Route path="/home" element={<ProtectedRoute><HomePage /></ProtectedRoute>} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
