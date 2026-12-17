import DeveloperFooter from '../components/ui/DeveloperFooter.jsx'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'
import { startGoogleLogin } from '../services/authApi.js'

export default function Register() {
  const { register, verifyRegistration, resendRegistrationCode } = useAuth()
  const navigate = useNavigate()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [otp, setOtp] = useState('')
  const [step, setStep] = useState('details')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleStartRegistration(event) {
    event.preventDefault()
    setError('')
    setNotice('')

    if (password !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }

    const passwordBytes = new TextEncoder().encode(password).length
    if (passwordBytes < 8 || passwordBytes > 72) {
      setError('Password must be between 8 and 72 UTF-8 bytes.')
      return
    }

    setLoading(true)
    try {
      await register(email.trim(), password)
      setStep('verify')
      setNotice('Verification email submitted. Check your inbox and spam folder. The code expires in 5 minutes.')
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleVerify(event) {
    event.preventDefault()
    setError('')
    setLoading(true)
    try {
      await verifyRegistration(email.trim(), otp.trim())
      navigate('/drive', { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleResend() {
    setError('')
    setNotice('')
    setLoading(true)
    try {
      await resendRegistrationCode(email.trim())
      setNotice('A new verification email was submitted. Check your inbox and spam folder.')
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <div className="auth-brand">
          <div className="auth-logo">N</div>
          <span>NexDrive</span>
        </div>

        {step === 'details' ? (
          <>
            <h1>Create your account</h1>
            <p className="auth-subtitle">
              Verify your email to create a secure NexDrive account.
            </p>

            {error && <div className="auth-error" role="alert">{error}</div>}

            <form onSubmit={handleStartRegistration}>
              <label htmlFor="email">Email address</label>
              <input
                id="email"
                type="email"
                placeholder="you@example.com"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                autoComplete="email"
                maxLength={254}
                required
              />

              <label htmlFor="password">Password</label>
              <input
                id="password"
                type="password"
                placeholder="At least 8 characters"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                autoComplete="new-password"
                minLength={8}
                required
              />

              <label htmlFor="confirmPassword">Confirm password</label>
              <input
                id="confirmPassword"
                type="password"
                placeholder="Re-enter your password"
                value={confirmPassword}
                onChange={(event) => setConfirmPassword(event.target.value)}
                autoComplete="new-password"
                required
              />

              <button className="auth-primary-button" disabled={loading}>
                {loading ? 'Sending verification code...' : 'Continue with email'}
              </button>
            </form>

            <div className="auth-divider"><span>OR</span></div>

            <button
              type="button"
              className="auth-google-button"
              onClick={startGoogleLogin}
              disabled={loading}
            >
              <span className="google-mark">G</span>
              Continue with Google
            </button>
          </>
        ) : (
          <>
            <h1>Verify your email</h1>
            <p className="auth-subtitle">
              Enter the 6-digit code sent to <strong>{email}</strong>. The code expires in 5 minutes.
            </p>

            {notice && <div className="auth-notice" role="status">{notice}</div>}
            {error && <div className="auth-error" role="alert">{error}</div>}

            <form onSubmit={handleVerify}>
              <label htmlFor="otp">Verification code</label>
              <input
                id="otp"
                type="text"
                inputMode="numeric"
                autoComplete="one-time-code"
                placeholder="000000"
                value={otp}
                onChange={(event) => setOtp(event.target.value.replace(/\D/g, '').slice(0, 6))}
                pattern="[0-9]{6}"
                maxLength={6}
                required
              />

              <button className="auth-primary-button" disabled={loading || otp.length !== 6}>
                {loading ? 'Verifying...' : 'Verify email and create account'}
              </button>
            </form>

            <button
              type="button"
              className="auth-google-button"
              onClick={handleResend}
              disabled={loading}
            >
              Resend verification code
            </button>

            <button
              type="button"
              className="auth-google-button"
              onClick={() => {
                setStep('details')
                setOtp('')
                setError('')
                setNotice('')
              }}
              disabled={loading}
            >
              Change email or password
            </button>
          </>
        )}

        <p className="auth-footer">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </section>
      <DeveloperFooter />
    </main>
  )
}
