
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react'

import {
  loginUser,
  registerUser,
  refreshSession,
  logoutUser,
  exchangeOAuthCode,
} from '../services/authApi.js'

import { configureAuthHandlers } from '../api/client.js'

const AuthContext = createContext(null)
const REFRESH_TOKEN_KEY = 'nexdrive_refresh_token'

export function AuthProvider({ children }) {
  const [accessToken, setAccessToken] = useState(null)
  const [isInitializing, setIsInitializing] = useState(true)

  const accessTokenRef = useRef(null)

  const saveSession = useCallback((authResponse) => {
    accessTokenRef.current = authResponse.accessToken
    setAccessToken(authResponse.accessToken)
    sessionStorage.setItem(REFRESH_TOKEN_KEY, authResponse.refreshToken)
  }, [])

  const clearSession = useCallback(() => {
    accessTokenRef.current = null
    setAccessToken(null)
    sessionStorage.removeItem(REFRESH_TOKEN_KEY)
  }, [])

  const login = useCallback(async (email, password) => {
    const response = await loginUser(email, password)
    saveSession(response)
    return response
  }, [saveSession])

  const register = useCallback(async (email, password) => {
    const response = await registerUser(email, password)
    saveSession(response)
    return response
  }, [saveSession])

  const completeGoogleLogin = useCallback(async (code) => {
    const response = await exchangeOAuthCode(code)
    saveSession(response)
    return response
  }, [saveSession])

  const refresh = useCallback(async () => {
    const refreshToken = sessionStorage.getItem(REFRESH_TOKEN_KEY)

    if (!refreshToken) {
      clearSession()
      return false
    }

    try {
      const response = await refreshSession(refreshToken)
      saveSession(response)
      return true
    } catch {
      clearSession()
      return false
    }
  }, [clearSession, saveSession])

  const logout = useCallback(async () => {
    const refreshToken = sessionStorage.getItem(REFRESH_TOKEN_KEY)

    try {
      if (refreshToken) {
        await logoutUser(refreshToken)
      }
    } finally {
      clearSession()
    }
  }, [clearSession])

  useEffect(() => {
    configureAuthHandlers({
      getAccessToken: () => accessTokenRef.current,
      refreshAccessToken: refresh,
      onAuthFailure: () => {
        clearSession()
        window.location.assign('/login')
      },
    })
  }, [refresh, clearSession])

  useEffect(() => {
    let active = true

    async function initialize() {
      const refreshToken = sessionStorage.getItem(REFRESH_TOKEN_KEY)

      if (refreshToken) {
        try {
          const response = await refreshSession(refreshToken)

          if (active) {
            saveSession(response)
          }
        } catch {
          if (active) {
            clearSession()
          }
        }
      }

      if (active) {
        setIsInitializing(false)
      }
    }

    initialize()

    return () => {
      active = false
    }
  }, [clearSession, saveSession])

  const value = useMemo(() => ({
    accessToken,
    isAuthenticated: Boolean(accessToken),
    isInitializing,
    login,
    register,
    logout,
    refresh,
    completeGoogleLogin,
  }), [
    accessToken,
    isInitializing,
    login,
    register,
    logout,
    refresh,
    completeGoogleLogin,
  ])

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const context = useContext(AuthContext)

  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider')
  }

  return context
}
