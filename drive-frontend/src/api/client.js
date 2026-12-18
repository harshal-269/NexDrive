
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
    const reason = error instanceof Error
      ? error.message
      : 'Unknown network error'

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

// XMLHttpRequest is used only for uploads because it supports
// upload progress events. Authentication and refresh behavior
// remain consistent with the regular request client.
function sendUploadRequest(path, formData, onProgress) {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest()

    xhr.open('POST', `${API_BASE_URL}${path}`)

    const token = getAccessToken()

    if (token) {
      xhr.setRequestHeader('Authorization', `Bearer ${token}`)
    }

    xhr.upload.addEventListener('progress', (event) => {
      if (event.lengthComputable && typeof onProgress === 'function') {
        const percentage = Math.round(
          (event.loaded / event.total) * 100
        )

        onProgress(percentage)
      }
    })

    xhr.addEventListener('load', () => {
      // Resolve HTTP responses (including 401) so the caller can refresh
      // authentication and retry before deciding whether the upload failed.
      resolve({
        ok: xhr.status >= 200 && xhr.status < 300,
        status: xhr.status,
        statusText: xhr.statusText,
        responseText: xhr.responseText,
        json: async () => JSON.parse(xhr.responseText),
      })
    })

    xhr.addEventListener('error', () => {
      reject(
        new Error(
          'Connection to Drive-Service failed. Check the server and network connection.'
        )
      )
    })

    xhr.addEventListener('timeout', () => {
      reject(new Error('Upload timed out. Please try again.'))
    })

    xhr.send(formData)
  })
}

export async function uploadRequestWithProgress(
  path,
  formData,
  onProgress
) {
  let response = await sendUploadRequest(
    path,
    formData,
    onProgress
  )

  if (response.status === 401) {
    const refreshed = getAccessToken() ? await refreshAccessToken() : false

    if (refreshed) {
      response = await sendUploadRequest(path, formData, onProgress)
    }

    if (response.status === 401) {
      onAuthFailure()
      throw new Error('Your session has expired. Please sign in again.')
    }
  }

  if (!response.ok) {
    let message = `Upload failed (${response.status}). Please try again.`

    try {
      const body = await response.json()
      message = body.detail || body.message || body.title || message
    } catch {
      // Keep the status-based fallback when the server returns no JSON.
    }

    throw new Error(message)
  }

  return response
}
