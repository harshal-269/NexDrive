import DeveloperFooter from '../components/ui/DeveloperFooter.jsx'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { confirmPasswordReset, requestPasswordReset } from '../services/authApi.js'

export default function ForgotPassword() {
  const [email, setEmail] = useState('')
  const [otp, setOtp] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [step, setStep] = useState('email')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleRequest(event) {
    event.preventDefault()
    setError('')
    setNotice('')
    setLoading(true)
    try {
      await requestPasswordReset(email.trim())
      setStep('verify')
      setNotice('If an account exists for this address, a reset code has been sent. Check your inbox and spam folder. The code expires in 5 minutes.')
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleConfirm(event) {
    event.preventDefault()
    setError('')
    if (password !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }
    const bytes = new TextEncoder().encode(password).length
    if (bytes < 8 || bytes > 72) {
      setError('Password must be between 8 and 72 UTF-8 bytes.')
      return
    }
    setLoading(true)
    try {
      await confirmPasswordReset(email.trim(), otp.trim(), password)
      setNotice('Password updated successfully. You can now sign in using your email and password.')
      setStep('complete')
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <div className="auth-brand"><div className="auth-logo">N</div><span>NexDrive</span></div>
        {step === 'email' && <>
          <h1>Set or reset password</h1>
          <p className="auth-subtitle">Enter the email linked to your NexDrive account. We'll send you a verification code.</p>
          {error && <div className="auth-error" role="alert">{error}</div>}
          <form onSubmit={handleRequest}>
            <label htmlFor="reset-email">Email address</label>
            <input id="reset-email" type="email" autoComplete="email" maxLength={254} placeholder="you@example.com" value={email} onChange={e => setEmail(e.target.value)} required />
            <button className="auth-primary-button" disabled={loading}>{loading ? 'Sending code...' : 'Send verification code'}</button>
          </form>
        </>}
        {step === 'verify' && <>
          <h1>Verify and set password</h1>
          <p className="auth-subtitle">Enter the 6-digit code sent to <strong>{email}</strong>, then choose a password.</p>
          {notice && <div className="auth-notice" role="status">{notice}</div>}
          {error && <div className="auth-error" role="alert">{error}</div>}
          <form onSubmit={handleConfirm}>
            <label htmlFor="reset-otp">Verification code</label>
            <input id="reset-otp" inputMode="numeric" autoComplete="one-time-code" placeholder="000000" value={otp} onChange={e => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))} pattern="[0-9]{6}" maxLength={6} required />
            <label htmlFor="new-password">New password</label>
            <input id="new-password" type="password" autoComplete="new-password" minLength={8} value={password} onChange={e => setPassword(e.target.value)} required />
            <label htmlFor="confirm-password">Confirm new password</label>
            <input id="confirm-password" type="password" autoComplete="new-password" value={confirmPassword} onChange={e => setConfirmPassword(e.target.value)} required />
            <button className="auth-primary-button" disabled={loading || otp.length !== 6}>{loading ? 'Updating password...' : 'Verify code and set password'}</button>
          </form>
        </>}
        {step === 'complete' && <>
          <h1>Password updated</h1>
          {notice && <div className="auth-notice" role="status">{notice}</div>}
          <Link className="auth-primary-button" style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', textDecoration: 'none' }} to="/login">Go to sign in</Link>
        </>}
        {step !== 'complete' && <p className="auth-footer"><Link to="/login">Back to sign in</Link></p>}
      </section>
      <DeveloperFooter />
    </main>
  )
}
