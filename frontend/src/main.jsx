import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'
import { AuthProvider } from './context/AuthContext.jsx'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    {/* AuthProvider wraps the entire app so any component can call useAuth() */}
    <AuthProvider>
      <App />
    </AuthProvider>
  </StrictMode>,
)
