
import { useEffect, useMemo, useRef, useState } from 'react'
import { useAuth } from '../../auth/AuthContext.jsx'
import { downloadFile } from '../../services/driveApi.js'
import Button from '../ui/Button.jsx'
import EmptyState from './EmptyState.jsx'
import ErrorState from './ErrorState.jsx'
import FileGrid from './FileGrid.jsx'
import FileTable from './FileTable.jsx'
import LoadingState from './LoadingState.jsx'
import StorageUsageCard from './StorageUsageCard.jsx'

const FILTERS = [
  { id: 'all', label: 'All files' },
  { id: 'folders', label: 'Folders' },
  { id: 'documents', label: 'Documents' },
  { id: 'images', label: 'Images' },
]

const VIEW_STORAGE_KEY = 'nexdrive-view'

function getSavedView() {
  try {
    return localStorage.getItem(VIEW_STORAGE_KEY) === 'grid'
      ? 'grid'
      : 'list'
  } catch {
    return 'list'
  }
}

function matchesFilter(item, filter) {
  if (filter === 'all') return true
  if (filter === 'folders') return item.kind === 'FOLDER'
  if (item.kind === 'FOLDER') return false

  const name = item.name?.toLowerCase() || ''
  const type = item.mediaType?.toLowerCase() || ''
  const extension = name.includes('.') ? name.split('.').pop() : ''

  if (filter === 'images') {
    return type.startsWith('image/') ||
      ['png', 'jpg', 'jpeg', 'gif', 'webp', 'bmp'].includes(extension)
  }

  return type.startsWith('text/') ||
    type.includes('pdf') ||
    ['pdf', 'doc', 'docx', 'txt', 'rtf', 'xls', 'xlsx', 'ppt', 'pptx', 'csv'].includes(extension)
}

function getAccountEmail(token) {
  if (!token) return ''

  try {
    const payload = token.split('.')[1]
    if (!payload) return ''

    const normalized = payload.replace(/-/g, '+').replace(/_/g, '/')
    const claims = JSON.parse(atob(normalized))

    return [
      claims.email,
      claims.preferred_username,
      claims.upn,
      claims.unique_name,
    ].find((value) => typeof value === 'string' && value.includes('@')) || ''
  } catch {
    return ''
  }
}

function SearchIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="10.8" cy="10.8" r="6.8" />
      <path d="m16 16 4.5 4.5" />
    </svg>
  )
}

function ProfileIcon({ email }) {
  return (
    <span className="account-avatar" aria-hidden="true">
      {email ? email[0].toUpperCase() : 'U'}
    </span>
  )
}

export default function ExplorerLayout({
  items,
  folderStack,
  currentFolder,
  onNavigate,
  onNavigateToBreadcrumb,
  onCreateFolder,
  onUpload,
  onDelete,
  onRefresh,
  onLogout,
  loading,
  error,
  uploadProgress,
}) {
  const inputRef = useRef(null)
  const accountMenuRef = useRef(null)
  const mutationLock = useRef(false)

  const { accessToken } = useAuth()

  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState('')
  const [folderDialog, setFolderDialog] = useState(false)
  const [folderName, setFolderName] = useState('')
  const [view, setView] = useState(getSavedView)
  const [loggingOut, setLoggingOut] = useState(false)
  const [search, setSearch] = useState('')
  const [activeFilter, setActiveFilter] = useState('all')
  const [accountMenuOpen, setAccountMenuOpen] = useState(false)
  const [uploadNoticeDismissed, setUploadNoticeDismissed] = useState(false)

  const accountEmail = useMemo(
    () => getAccountEmail(accessToken),
    [accessToken]
  )

  const filteredItems = useMemo(() => {
    const query = search.trim().toLowerCase()

    return items.filter((item) =>
      matchesFilter(item, activeFilter) &&
      (!query || item.name?.toLowerCase().includes(query))
    )
  }, [items, search, activeFilter])

  const notice = actionError || error

  function changeView(nextView) {
    setView(nextView)

    try {
      localStorage.setItem(VIEW_STORAGE_KEY, nextView)
    } catch {
      // The selected view still works for this session.
    }
  }

  useEffect(() => {
    if (!accountMenuOpen) return

    function closeOnOutsideClick(event) {
      if (!accountMenuRef.current?.contains(event.target)) {
        setAccountMenuOpen(false)
      }
    }

    function closeOnEscape(event) {
      if (event.key === 'Escape') setAccountMenuOpen(false)
    }

    document.addEventListener('pointerdown', closeOnOutsideClick)
    document.addEventListener('keydown', closeOnEscape)

    return () => {
      document.removeEventListener('pointerdown', closeOnOutsideClick)
      document.removeEventListener('keydown', closeOnEscape)
    }
  }, [accountMenuOpen])

  useEffect(() => {
    setUploadNoticeDismissed(false)
  }, [uploadProgress?.fileName, uploadProgress?.status])

  async function runAction(action) {
    if (mutationLock.current) return

    mutationLock.current = true
    setBusy(true)
    setActionError('')

    try {
      await action()
    } catch (e) {
      setActionError(e.message || 'Something went wrong.')
    } finally {
      mutationLock.current = false
      setBusy(false)
    }
  }

  async function uploadSelected(event) {
    const file = event.target.files?.[0]
    event.target.value = ''

    if (file) {
      await runAction(() => onUpload(file))
    }
  }

  async function submitFolder(event) {
    event.preventDefault()
    const name = folderName.trim()
    if (!name) return

    await runAction(async () => {
      await onCreateFolder(name)
      setFolderDialog(false)
      setFolderName('')
    })
  }

  async function removeItem(item) {
    if (!window.confirm(`Delete "${item.name}"?`)) return
    await runAction(() => onDelete(item))
  }

  async function handleLogout() {
    if (loggingOut) return

    setLoggingOut(true)
    setAccountMenuOpen(false)
    await onLogout()
  }

  const uploadPercentage = Math.min(
    100,
    Math.max(0, Number(uploadProgress?.percentage) || 0)
  )

  const isUploading = uploadProgress?.status === 'uploading'
  const uploadSucceeded = uploadProgress?.status === 'success'
  const uploadFailed = uploadProgress?.status === 'error'

  return (
    <div className="app-shell workspace-shell">
      <header className="topbar workspace-header">
        <button
          className="brand"
          onClick={() => onNavigate(null)}
          aria-label="Go to My Drive"
        >
          <span className="brand-mark" aria-hidden="true">
            <i /><i /><i />
          </span>
          <span className="brand-name">
            Nex<strong>Drive</strong>
          </span>
        </button>

        <div className="header-search">
          <SearchIcon />
          <input
            aria-label="Search files and folders"
            placeholder="Search in NexDrive"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
          {search && (
            <button
              type="button"
              aria-label="Clear search"
              onClick={() => setSearch('')}
            >
              ×
            </button>
          )}
        </div>

        <div className="account-menu" ref={accountMenuRef}>
          <button
            type="button"
            className="account-trigger"
            aria-label="Open account menu"
            aria-haspopup="menu"
            aria-expanded={accountMenuOpen}
            onClick={() => setAccountMenuOpen((open) => !open)}
            disabled={loggingOut}
          >
            <ProfileIcon email={accountEmail} />
            <svg className="account-chevron" viewBox="0 0 24 24" aria-hidden="true">
              <path d="m7 10 5 5 5-5" />
            </svg>
          </button>

          {accountMenuOpen && (
            <div className="account-dropdown" role="menu">
              <div className="account-details">
                <ProfileIcon email={accountEmail} />
                <div className="account-identity">
                  <span className="account-label">Signed in as</span>
                  <span className="account-email">
                    {accountEmail || 'Account email unavailable'}
                  </span>
                </div>
              </div>

              <div className="account-divider" />

              <button
                type="button"
                className="account-logout"
                role="menuitem"
                onClick={handleLogout}
                disabled={loggingOut}
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M10 17l5-5-5-5M15 12H3" />
                  <path d="M12 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-6" />
                </svg>
                {loggingOut ? 'Signing out…' : 'Sign out'}
              </button>
            </div>
          )}
        </div>
      </header>

      <aside className="sidebar workspace-sidebar">
        <Button
          className="new-button"
          onClick={() => {
            setFolderName('')
            setFolderDialog(true)
          }}
          disabled={busy || loggingOut}
        >
          <span className="new-plus" aria-hidden="true">＋</span>
          New folder
        </Button>

        <div className="sidebar-section-label">WORKSPACE</div>

        <nav className="side-nav" aria-label="Main navigation">
          <button
            className={`nav-item ${currentFolder ? '' : 'active'}`}
            onClick={() => onNavigate(null)}
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="m3.5 10 8.5-7 8.5 7v10a1 1 0 0 1-1 1h-15a1 1 0 0 1-1-1z" />
              <path d="M9 21v-7h6v7" />
            </svg>
            My Drive
          </button>
        </nav>

        {currentFolder && (
          <div className="sidebar-current-folder">
            <span>Current folder</span>
            <strong title={currentFolder.name}>{currentFolder.name}</strong>
          </div>
        )}

        <div className="sidebar-bottom">
          <StorageUsageCard />

          <div className="sidebar-footer">
            <span className="sidebar-footer-icon">◇</span>
            <span>NexDrive</span>
          </div>
        </div>
      </aside>

      <main className="main-content workspace-main">
        <div className="breadcrumbs-row">
          <nav className="breadcrumbs" aria-label="Breadcrumb">
            <button onClick={() => onNavigate(null)}>My Drive</button>

            {folderStack.map((folder, index) => (
              <span className="breadcrumb-segment" key={folder.id}>
                <span aria-hidden="true">›</span>
                <button
                  className={`crumb-button ${
                    index === folderStack.length - 1 ? 'current-crumb' : ''
                  }`}
                  onClick={() => onNavigateToBreadcrumb(index)}
                >
                  {folder.name}
                </button>
              </span>
            ))}
          </nav>
        </div>

        <div className="workspace-heading">
          <div className="toolbar-heading">
            <span className="section-kicker">
              {currentFolder ? 'FOLDER' : 'YOUR FILES'}
            </span>
            <h1>{currentFolder?.name || 'My Drive'}</h1>
          </div>

          <div className="workspace-actions">
            <div className="view-switch" role="group" aria-label="File layout">
              <button
                className={view === 'list' ? 'selected' : ''}
                aria-label="List view"
                aria-pressed={view === 'list'}
                onClick={() => changeView('list')}
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M8 6h12M8 12h12M8 18h12M3.5 6h.1M3.5 12h.1M3.5 18h.1" />
                </svg>
              </button>
              <button
                className={view === 'grid' ? 'selected' : ''}
                aria-label="Grid view"
                aria-pressed={view === 'grid'}
                onClick={() => changeView('grid')}
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="3.5" y="3.5" width="7" height="7" rx="1" />
                  <rect x="13.5" y="3.5" width="7" height="7" rx="1" />
                  <rect x="3.5" y="13.5" width="7" height="7" rx="1" />
                  <rect x="13.5" y="13.5" width="7" height="7" rx="1" />
                </svg>
              </button>
            </div>

            <Button
              variant="secondary"
              onClick={() => inputRef.current?.click()}
              disabled={busy || loggingOut || isUploading}
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M12 16V4m0 0L7.5 8.5M12 4l4.5 4.5M5 14v5.5h14V14" />
              </svg>
              Upload files
            </Button>

            <input
              ref={inputRef}
              className="visually-hidden"
              type="file"
              onChange={uploadSelected}
            />
          </div>
        </div>

        {uploadProgress && !uploadNoticeDismissed && (
          <section
            className="upload-progress-panel"
            aria-live="polite"
            aria-label="File upload status"
          >
            <div className="upload-progress-top">
              <div className="upload-progress-file">
                <span className="upload-file-icon" aria-hidden="true">
                  {uploadSucceeded ? '✓' : uploadFailed ? '!' : '↑'}
                </span>

                <div className="upload-progress-details">
                  <strong title={uploadProgress.fileName}>
                    {uploadProgress.fileName || 'File upload'}
                  </strong>

                  <span>
                    {isUploading && `Uploading · ${uploadPercentage}%`}
                    {uploadSucceeded && 'Upload completed successfully'}
                    {uploadFailed && 'Upload failed'}
                  </span>
                </div>
              </div>

              <div className="upload-progress-actions">
                <strong>
                  {isUploading
                    ? `${uploadPercentage}%`
                    : uploadSucceeded
                      ? 'Done'
                      : 'Failed'}
                </strong>

                {!isUploading && (
                  <button
                    type="button"
                    aria-label="Dismiss upload notification"
                    onClick={() => setUploadNoticeDismissed(true)}
                  >
                    ×
                  </button>
                )}
              </div>
            </div>

            <div className={`upload-progress-track ${uploadFailed ? 'has-error' : ''}`}>
              <div
                className="upload-progress-fill"
                style={{
                  width: `${uploadSucceeded ? 100 : uploadPercentage}%`,
                }}
              />
            </div>

            {uploadFailed && (
              <p className="upload-progress-error">
                {uploadProgress.message || 'Something went wrong while uploading the file.'}
              </p>
            )}
          </section>
        )}

        <section className="content-card workspace-content" aria-label="Files and folders">
          <div className="file-filters" role="group" aria-label="Filter files">
            {FILTERS.map((filter) => (
              <button
                key={filter.id}
                className={
                  activeFilter === filter.id
                    ? 'filter-chip active'
                    : 'filter-chip'
                }
                onClick={() => setActiveFilter(filter.id)}
                aria-pressed={activeFilter === filter.id}
              >
                {filter.label}
              </button>
            ))}

            <span className="filter-count">
              {filteredItems.length} {filteredItems.length === 1 ? 'item' : 'items'}
            </span>
          </div>

          {notice ? (
            <ErrorState
              message={notice}
              onRetry={() => {
                setActionError('')
                onRefresh()
              }}
            />
          ) : loading ? (
            <LoadingState />
          ) : items.length === 0 ? (
            <EmptyState />
          ) : filteredItems.length === 0 ? (
            <div className="no-results">
              <h3>No matching files</h3>
              <p>Try another search or choose a different filter.</p>
              <button
                onClick={() => {
                  setSearch('')
                  setActiveFilter('all')
                }}
              >
                Clear filters
              </button>
            </div>
          ) : view === 'grid' ? (
            <FileGrid
              items={filteredItems}
              onOpenFolder={onNavigate}
              onDownload={(item) => runAction(() => downloadFile(item))}
              onDelete={removeItem}
              busy={busy || loggingOut}
            />
          ) : (
            <FileTable
              items={filteredItems}
              onOpenFolder={onNavigate}
              onDownload={(item) => runAction(() => downloadFile(item))}
              onDelete={removeItem}
              busy={busy || loggingOut}
            />
          )}

          {busy && (
            <div className="busy-caption" role="status">
              Updating your drive…
            </div>
          )}
        </section>

        <footer className="page-footer">
          <span>© NexDrive</span>
          <span>Personal cloud storage</span>
        </footer>
      </main>

      {folderDialog && (
        <div
          className="modal-backdrop"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) {
              setFolderDialog(false)
            }
          }}
        >
          <form
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="folder-modal-title"
            onSubmit={submitFolder}
          >
            <h2 id="folder-modal-title">Create folder</h2>
            <p>
              Create a folder in {currentFolder?.name || 'My Drive'}.
            </p>

            <label className="field-label" htmlFor="folder-name">
              Folder name
            </label>

            <input
              autoFocus
              id="folder-name"
              className="text-field"
              value={folderName}
              onChange={(event) => setFolderName(event.target.value)}
              maxLength={255}
              required
            />

            <div className="modal-actions">
              <Button
                type="button"
                variant="quiet"
                onClick={() => setFolderDialog(false)}
              >
                Cancel
              </Button>
              <Button type="submit" disabled={!folderName.trim() || busy}>
                {busy ? 'Creating…' : 'Create folder'}
              </Button>
            </div>
          </form>
        </div>
      )}
    </div>
  )
}
