const configuredBaseUrl =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8091'

export const API_BASE_URL = configuredBaseUrl.replace(/\/$/, '')

let getAccessToken = () => null
let refreshAccessToken = async () => false
let onAuthFailure = () => {}

export function configureAuthHandlers(handlers) {
  getAccessToken = handlers.getAccessToken
  refreshAccessToken = handlers.refreshAccessToken
  onAuthFailure = handlers.onAuthFailure
}

async function sendRequest(path, options = {}) {
  const headers = new Headers(options.headers || {})
  const token = getAccessToken()

  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  try {
    return await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers,
    })
  } catch (error) {
    const reason = error instanceof Error ? error.message : 'Unknown network error'
    throw new Error(
      `Connection to Drive-Service failed (${reason}). This is a network/connection failure, not an HTTP response. Check the Drive-Service console and server upload limits.`
    )
  }
}

async function parseError(response) {
  let message = `Request failed (${response.status})`

  try {
    const body = await response.json()
    message = body.detail || body.message || body.title || message
  } catch {
    // Some responses have no JSON body.
  }

  return new Error(message)
}

export async function request(path, options = {}) {
  let response = await sendRequest(path, options)

  if (response.status === 401 && getAccessToken()) {
    const refreshed = await refreshAccessToken()

    if (refreshed) {
      response = await sendRequest(path, options)
    } else {
      onAuthFailure()
      throw new Error('Your session has expired. Please sign in again.')
    }
  }

  if (!response.ok) {
    throw await parseError(response)
  }

  return response
}
