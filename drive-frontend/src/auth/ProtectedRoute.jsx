
import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from './AuthContext.jsx'

export default function ProtectedRoute() {
  const { isAuthenticated, isInitializing } = useAuth()

  if (isInitializing) {
    return <div className="auth-loading">Loading NexDrive...</div>
  }

  return isAuthenticated
    ? <Outlet />
    : <Navigate to="/login" replace />
}
