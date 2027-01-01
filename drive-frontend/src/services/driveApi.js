
import {
  request,
  uploadRequestWithProgress
} from '../api/client.js'

const MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024

// Keep this list aligned with Drive-Service FileValidationService.
const ALLOWED_UPLOAD_EXTENSIONS = new Set([
  'jpg', 'jpeg', 'png', 'gif', 'webp', 'pdf',
  'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx',
  'txt', 'csv', 'zip',
])

export async function listItems(parentId = null) {
  const query = parentId
    ? `?parentId=${encodeURIComponent(parentId)}`
    : ''

  return (await request(`/api/items${query}`)).json()
}

export async function getItem(id) {
  return (await request('/api/items/' + encodeURIComponent(id))).json()
}

export async function createFolder(name, parentId = null) {
  return (await request('/api/folders', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, parentId }),
  })).json()
}

export async function uploadFile(file, parentId = null, onProgress) {
  if (!file) {
    throw new Error('Please select a file to upload.')
  }

  const extension = file.name?.includes('.')
    ? file.name.split('.').pop().toLowerCase()
    : ''

  if (!ALLOWED_UPLOAD_EXTENSIONS.has(extension)) {
    throw new Error(
      `“${extension ? `.${extension}` : file.name}” files are not supported. Allowed formats: PDF, Word, Excel, PowerPoint, images (JPG, PNG, GIF, WebP), TXT, CSV and ZIP.`
    )
  }

  if (file.size > MAX_FILE_SIZE_BYTES) {
    throw new Error(
      'Maximum file size is 10 MB. Please choose a smaller file.'
    )
  }

  const formData = new FormData()
  formData.append('file', file)

  const query = parentId
    ? `?parentId=${encodeURIComponent(parentId)}`
    : ''

  const response = await uploadRequestWithProgress(
    `/api/files${query}`,
    formData,
    onProgress
  )

  return response.json()
}

export async function downloadFile(item) {
  const response = await request(
    `/api/files/download/${encodeURIComponent(item.id)}`
  )

  const objectUrl = URL.createObjectURL(await response.blob())

  const link = document.createElement('a')
  link.href = objectUrl
  link.download =
    filenameFromDisposition(
      response.headers.get('Content-Disposition')
    ) || item.name || 'download'

  document.body.append(link)
  link.click()
  link.remove()

  window.setTimeout(() => URL.revokeObjectURL(objectUrl), 1000)
}

export async function getFilePreview(item) {
  const response = await request(
    `/api/files/download/${encodeURIComponent(item.id)}`
  )

  return response.blob()
}

function filenameFromDisposition(header) {
  if (!header) return null

  const encoded = header.match(/filename\*=UTF-8''([^;]+)/i)

  if (encoded) {
    try {
      return decodeURIComponent(
        encoded[1].trim().replace(/^"|"$/g, '')
      )
    } catch {
      // Fall through to filename=.
    }
  }

  const plain = header.match(/filename="?([^";]+)"?/i)
  return plain?.[1]?.trim() || null
}

export async function deleteItem(id) {
  await request(`/api/items/${encodeURIComponent(id)}`, {
    method: 'DELETE'
  })
}

export async function listBin() {
  return (await request('/api/bin')).json()
}

export async function restoreItem(id) {
  await request(`/api/bin/${encodeURIComponent(id)}/restore`, {
    method: 'POST'
  })
}

export async function permanentlyDeleteItem(id, fromBin = true) {
  const endpoint = fromBin
    ? `/api/bin/${encodeURIComponent(id)}`
    : `/api/items/${encodeURIComponent(id)}/permanent`

  await request(endpoint, { method: 'DELETE' })
}

export async function emptyBin() {
  await request('/api/bin', { method: 'DELETE' })
}

export async function getStorageUsage() {
  return (await request('/api/storage/usage')).json()
}
