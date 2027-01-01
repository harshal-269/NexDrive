import { useCallback, useEffect, useRef, useState } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useNavigate, useParams } from 'react-router-dom'
import ExplorerLayout from './components/explorer/ExplorerLayout.jsx'
import { createFolder, deleteItem, emptyBin, getItem, listBin, listItems, permanentlyDeleteItem, restoreItem, uploadFile } from './services/driveApi.js'
import { AuthProvider, useAuth } from './auth/AuthContext.jsx'
import ProtectedRoute from './auth/ProtectedRoute.jsx'
import PublicOnlyRoute from './auth/PublicOnlyRoute.jsx'
import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import ForgotPassword from './pages/ForgotPassword.jsx'
import OAuthCallback from './pages/OAuthCallback.jsx'

function DrivePage({ isBinView = false }) {
  const { logout } = useAuth()
  const navigate = useNavigate()
  const { folderId } = useParams()
  const [items, setItems] = useState([])
  const [binItems, setBinItems] = useState([])
  const [folderStack, setFolderStack] = useState([])
  const currentFolder = folderStack.at(-1) ?? null
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [uploadProgress, setUploadProgress] = useState(null)
  const requestGeneration = useRef(0)
  const binRequestGeneration = useRef(0)

  useEffect(() => {
    if (uploadProgress?.status !== 'success') return undefined
    const timeout = window.setTimeout(() => setUploadProgress(null), 3000)
    return () => window.clearTimeout(timeout)
  }, [uploadProgress?.status, uploadProgress?.fileName])

  useEffect(() => {
    let cancelled = false
    async function resolveFolderPath() {
      if (isBinView || !folderId) { setFolderStack([]); return }
      setLoading(true)
      setError('')
      try {
        const ancestors = []
        const visited = new Set()
        let nextId = folderId
        while (nextId) {
          if (visited.has(nextId) || ancestors.length >= 100) throw new Error('Invalid folder hierarchy.')
          visited.add(nextId)
          const folder = await getItem(nextId)
          if (folder.kind !== 'FOLDER') throw new Error('The requested item is not a folder.')
          ancestors.unshift(folder)
          nextId = folder.parentId || null
        }
        if (!cancelled) setFolderStack(ancestors)
      } catch (e) {
        if (!cancelled) { setError(e.message || 'Unable to open this folder.'); navigate('/drive', { replace: true }) }
      }
    }
    resolveFolderPath()
    return () => { cancelled = true }
  }, [folderId, isBinView, navigate])

  const refresh = useCallback(async () => {
    const generation = ++requestGeneration.current
    setLoading(true); setError('')
    try {
      const nextItems = await listItems(folderId || null)
      if (generation === requestGeneration.current) setItems(nextItems)
    } catch (e) {
      if (generation === requestGeneration.current) setError(e.message)
    } finally {
      if (generation === requestGeneration.current) setLoading(false)
    }
  }, [folderId])

  const refreshBin = useCallback(async () => {
    const generation = ++binRequestGeneration.current
    setLoading(true); setError('')
    try {
      const nextItems = await listBin()
      if (generation === binRequestGeneration.current) setBinItems(nextItems)
    } catch (e) {
      if (generation === binRequestGeneration.current) setError(e.message)
    } finally {
      if (generation === binRequestGeneration.current) setLoading(false)
    }
  }, [])

  useEffect(() => { if (isBinView) refreshBin(); else refresh() }, [isBinView, refresh, refreshBin])
  function showBin() { navigate('/bin') }
  function showDrive() { navigate('/drive') }
  function navigateTo(folder) { navigate(folder ? '/drive/folder/' + encodeURIComponent(folder.id) : '/drive') }
  function navigateToBreadcrumb(index) {
    const folder = folderStack[index]
    navigate(folder ? '/drive/folder/' + encodeURIComponent(folder.id) : '/drive')
  }

  async function handleCreateFolder(name) { await createFolder(name, folderId || null); return refresh() }
  async function handleUpload(file) {
    setUploadProgress({ fileName: file.name, percentage: 0, status: 'uploading' })
    try {
      await uploadFile(file, folderId || null, percentage => setUploadProgress({ fileName: file.name, percentage, status: 'uploading' }))
      setUploadProgress({ fileName: file.name, percentage: 100, status: 'success' })
      await refresh()
    } catch (e) {
      setUploadProgress({ fileName: file.name, percentage: 0, status: 'error', message: e.message })
      throw e
    }
  }
  async function handleDelete(item) { await deleteItem(item.id); return isBinView ? refreshBin() : refresh() }
  async function handlePermanentDelete(item) { await permanentlyDeleteItem(item.id, isBinView); return isBinView ? refreshBin() : refresh() }
  async function handleRestore(item) { await restoreItem(item.id); return refreshBin() }
  async function handleEmptyBin() { await emptyBin(); return refreshBin() }
  async function handleLogout() {
    try { await logout() } catch { /* AuthContext clears the local session. */ }
    navigate('/login', { replace: true })
  }

  return <ExplorerLayout
    items={isBinView ? binItems : items}
    isBinView={isBinView}
    onShowBin={showBin}
    onShowDrive={showDrive}
    onPermanentDelete={handlePermanentDelete}
    onRestore={handleRestore}
    onEmptyBin={handleEmptyBin}
    currentFolder={isBinView ? null : currentFolder}
    folderStack={isBinView ? [] : folderStack}
    onNavigate={navigateTo}
    onNavigateToBreadcrumb={navigateToBreadcrumb}
    onCreateFolder={handleCreateFolder}
    onUpload={handleUpload}
    onDelete={handleDelete}
    onRefresh={isBinView ? refreshBin : refresh}
    onLogout={handleLogout}
    loading={loading}
    error={error}
    uploadProgress={uploadProgress}
  />
}

function AppRoutes() {
  return <Routes>
    <Route path="/" element={<Navigate to="/drive" replace />} />
    <Route element={<PublicOnlyRoute />}>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/forgot-password" element={<ForgotPassword />} />
    </Route>
    <Route path="/oauth/callback" element={<OAuthCallback />} />
    <Route element={<ProtectedRoute />}>
      <Route path="/drive" element={<DrivePage />} />
      <Route path="/drive/folder/:folderId" element={<DrivePage />} />
      <Route path="/bin" element={<DrivePage isBinView />} />
    </Route>
    <Route path="*" element={<Navigate to="/drive" replace />} />
  </Routes>
}
export default function App() {
  return <BrowserRouter><AuthProvider><AppRoutes /></AuthProvider></BrowserRouter>
}
