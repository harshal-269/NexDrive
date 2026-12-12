
import { useEffect, useRef, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'

export default function OAuthCallback() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const { completeGoogleLogin } = useAuth()
  const [error, setError] = useState('')
  const started = useRef(false)

  useEffect(() => {
    if (started.current) return
    started.current = true

    async function completeLogin() {
      const code = searchParams.get('code')

      if (!code) {
        setError('Google did not return an authorization code.')
        return
      }

      try {
        await completeGoogleLogin(code)
        navigate('/drive', { replace: true })
      } catch (err) {
        setError(err.message)
      }
    }

    completeLogin()
  }, [searchParams, completeGoogleLogin, navigate])

  return (
    <main className="auth-page">
      <section className="auth-card auth-callback">
        {error ? (
          <>
            <h1>Authentication failed</h1>
            <p className="auth-error">{error}</p>
            <button
              className="auth-primary-button"
              onClick={() => navigate('/login', { replace: true })}
            >
              Back to login
            </button>
          </>
        ) : (
          <>
            <div className="auth-spinner" />
            <h1>Signing you in...</h1>
            <p className="auth-subtitle">
              Completing your NexDrive authentication.
            </p>
          </>
        )}
      </section>
    </main>
  )
}
