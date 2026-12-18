import { useCallback, useEffect, useRef, useState } from 'react'
import {
  BrowserRouter,
  Navigate,
  Route,
  Routes,
  useNavigate,
} from 'react-router-dom'

import ExplorerLayout from './components/explorer/ExplorerLayout.jsx'
import {
  createFolder,
  deleteItem,
  emptyBin,
  listBin,
  listItems,
  permanentlyDeleteItem,
  restoreItem,
  uploadFile
} from './services/driveApi.js'

import { AuthProvider, useAuth } from './auth/AuthContext.jsx'
import ProtectedRoute from './auth/ProtectedRoute.jsx'
import PublicOnlyRoute from './auth/PublicOnlyRoute.jsx'

import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import ForgotPassword from './pages/ForgotPassword.jsx'
import OAuthCallback from './pages/OAuthCallback.jsx'

function DrivePage() {
  const { logout } = useAuth()
  const navigate = useNavigate()

  const [items, setItems] = useState([])
  const [binItems, setBinItems] = useState([])
  const [activeSection, setActiveSection] = useState('drive')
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

  const refresh = useCallback(async () => {
    const generation = ++requestGeneration.current

    setLoading(true)
    setError('')

    try {
      const nextItems = await listItems(currentFolder?.id ?? null)

      if (generation === requestGeneration.current) {
        setItems(nextItems)
      }
    } catch (requestError) {
      if (generation === requestGeneration.current) {
        setError(requestError.message)
      }
    } finally {
      if (generation === requestGeneration.current) {
        setLoading(false)
      }
    }
  }, [currentFolder])

  const refreshBin = useCallback(async () => {
    const generation = ++binRequestGeneration.current
    setLoading(true)
    setError('')
    try {
      const nextItems = await listBin()
      if (generation === binRequestGeneration.current) setBinItems(nextItems)
    } catch (requestError) {
      if (generation === binRequestGeneration.current) setError(requestError.message)
    } finally {
      if (generation === binRequestGeneration.current) setLoading(false)
    }
  }, [])

  function showBin() {
    setActiveSection('bin')
    setFolderStack([])
    refreshBin()
  }

  function showDrive() {
    setActiveSection('drive')
    setFolderStack([])
    refresh()
  }

  function navigateTo(folder) {
    setActiveSection('drive')
    if (!folder) {
      setFolderStack([])
      return
    }

    setFolderStack((stack) => [...stack, folder])
  }

  function navigateToBreadcrumb(index) {
    setFolderStack((stack) => stack.slice(0, index + 1))
  }

  useEffect(() => {
    refresh()
  }, [refresh])

  async function handleCreateFolder(name) {
    await createFolder(name, currentFolder?.id ?? null)
    return refresh()
  }

  async function handleUpload(file) {
    setUploadProgress({
      fileName: file.name,
      percentage: 0,
      status: 'uploading'
    })

    try {
      await uploadFile(
        file,
        currentFolder?.id ?? null,
        (percentage) => {
          setUploadProgress({
            fileName: file.name,
            percentage,
            status: 'uploading'
          })
        }
      )

      setUploadProgress({
        fileName: file.name,
        percentage: 100,
        status: 'success'
      })

      await refresh()
    } catch (uploadError) {
      setUploadProgress({
        fileName: file.name,
        percentage: 0,
        status: 'error',
        message: uploadError.message
      })

      throw uploadError
    }
  }

  async function handleDelete(item) {
    await deleteItem(item.id)
    return activeSection === 'bin' ? refreshBin() : refresh()
  }

  async function handlePermanentDelete(item) {
    await permanentlyDeleteItem(item.id, activeSection === 'bin')
    return activeSection === 'bin' ? refreshBin() : refresh()
  }

  async function handleRestore(item) {
    await restoreItem(item.id)
    return refreshBin()
  }

  async function handleEmptyBin() {
    await emptyBin()
    return refreshBin()
  }

  async function handleLogout() {
    try {
      await logout()
    } catch {
      // The local session is cleared by AuthContext even if the server
      // cannot be reached. Continue to the login screen either way.
    }

    // Replace the protected page instead of adding a login entry behind it.
    navigate('/login', { replace: true })
  }

  return (
    <ExplorerLayout
      items={activeSection === 'bin' ? binItems : items}
      isBinView={activeSection === 'bin'}
      onShowBin={showBin}
      onShowDrive={showDrive}
      onPermanentDelete={handlePermanentDelete}
      onRestore={handleRestore}
      onEmptyBin={handleEmptyBin}
      currentFolder={activeSection === 'bin' ? null : currentFolder}
      folderStack={folderStack}
      onNavigate={navigateTo}
      onNavigateToBreadcrumb={navigateToBreadcrumb}
      onCreateFolder={handleCreateFolder}
      onUpload={handleUpload}
      onDelete={handleDelete}
      onRefresh={activeSection === 'bin' ? refreshBin : refresh}
      onLogout={handleLogout}
      loading={loading}
      error={error}
      uploadProgress={uploadProgress}
    />
  )
}

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/drive" replace />} />

      <Route element={<PublicOnlyRoute />}>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />
      </Route>

      <Route path="/oauth/callback" element={<OAuthCallback />} />

      <Route element={<ProtectedRoute />}>
        <Route path="/drive" element={<DrivePage />} />
      </Route>

      <Route path="*" element={<Navigate to="/drive" replace />} />
    </Routes>
  )
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </BrowserRouter>
  )
}
