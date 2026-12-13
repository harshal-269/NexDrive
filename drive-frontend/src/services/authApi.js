const AUTH_API_BASE_URL = (
  import.meta.env.VITE_AUTH_API_BASE_URL || 'http://localhost:8093'
).replace(/\/$/, '')

async function authRequest(path, options = {}) {
  let response

  try {
    response = await fetch(`${AUTH_API_BASE_URL}${path}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...options.headers,
      },
    })
  } catch {
    throw new Error('Could not connect to the Auth Service. Check whether it is running on port 8093.')
  }

  if (!response.ok) {
    let message = `Authentication failed (${response.status})`

    try {
      const body = await response.json()
      message = body.detail || body.message || body.title || message
    } catch {
      // Response did not contain JSON.
    }

    throw new Error(message)
  }

  if (response.status === 204) return null
  return response.json()
}

export function registerUser(email, password) {
  return authRequest('/api/auth/register', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  })
}

export function verifyRegistrationOtp(email, otp) {
  return authRequest('/api/auth/register/verify', {
    method: 'POST',
    body: JSON.stringify({ email, otp }),
  })
}

export function resendRegistrationOtp(email) {
  return authRequest('/api/auth/register/resend', {
    method: 'POST',
    body: JSON.stringify({ email }),
  })
}

export function requestPasswordReset(email) {
  return authRequest('/api/auth/password/forgot', { method: 'POST', body: JSON.stringify({ email }) })
}

export function confirmPasswordReset(email, otp, newPassword) {
  return authRequest('/api/auth/password/reset', { method: 'POST', body: JSON.stringify({ email, otp, newPassword }) })
}

export function loginUser(email, password) {
  return authRequest('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  })
}

export function refreshSession(refreshToken) {
  return authRequest('/api/auth/refresh', {
    method: 'POST',
    body: JSON.stringify({ refreshToken }),
  })
}

export function logoutUser(refreshToken) {
  return authRequest('/api/auth/logout', {
    method: 'POST',
    body: JSON.stringify({ refreshToken }),
  })
}

export function exchangeOAuthCode(code) {
  return authRequest('/api/auth/oauth/exchange', {
    method: 'POST',
    body: JSON.stringify({ code }),
  })
}

export function startGoogleLogin() {
  window.location.href = `${AUTH_API_BASE_URL}/oauth2/authorization/google`
}
