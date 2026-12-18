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
  verifyRegistrationOtp,
  resendRegistrationOtp,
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
  const refreshPromiseRef = useRef(null)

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

  const register = useCallback((email, password) => {
    return registerUser(email, password)
  }, [])

  const verifyRegistration = useCallback(async (email, otp) => {
    const response = await verifyRegistrationOtp(email, otp)
    saveSession(response)
    return response
  }, [saveSession])

  const resendRegistrationCode = useCallback((email) => {
    return resendRegistrationOtp(email)
  }, [])

  const completeGoogleLogin = useCallback(async (code) => {
    const response = await exchangeOAuthCode(code)
    saveSession(response)
    return response
  }, [saveSession])

  // A refresh token is single-use. Share one in-flight rotation across all
  // simultaneous 401 responses so parallel requests cannot trigger replay
  // detection and revoke the entire token family.
  const refresh = useCallback(async () => {
    if (refreshPromiseRef.current) {
      return refreshPromiseRef.current
    }

    const operation = (async () => {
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
    })()

    refreshPromiseRef.current = operation

    try {
      return await operation
    } finally {
      if (refreshPromiseRef.current === operation) {
        refreshPromiseRef.current = null
      }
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
        // Replace the expired protected page so Back cannot reopen it.
        window.location.replace('/login')
      },
    })
  }, [refresh, clearSession])

  useEffect(() => {
    let active = true

    async function initialize() {
      if (sessionStorage.getItem(REFRESH_TOKEN_KEY)) {
        await refresh()
      }

      if (active) {
        setIsInitializing(false)
      }
    }

    initialize()

    return () => {
      active = false
    }
  }, [refresh])

  const value = useMemo(() => ({
    accessToken,
    isAuthenticated: Boolean(accessToken),
    isInitializing,
    login,
    register,
    verifyRegistration,
    resendRegistrationCode,
    logout,
    refresh,
    completeGoogleLogin,
  }), [
    accessToken,
    isInitializing,
    login,
    register,
    verifyRegistration,
    resendRegistrationCode,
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
