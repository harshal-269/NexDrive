import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from './AuthContext.jsx'

// Signed-in users should not be able to revisit login, registration,
// or password-reset screens through browser history or direct URLs.
export default function PublicOnlyRoute() {
  const { isAuthenticated, isInitializing } = useAuth()

  if (isInitializing) {
    return <div className="auth-loading">Loading NexDrive...</div>
  }

  return isAuthenticated
    ? <Navigate to="/drive" replace />
    : <Outlet />
}
