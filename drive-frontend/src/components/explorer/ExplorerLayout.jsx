
import { useEffect, useMemo, useRef, useState } from 'react'
import { useAuth } from '../../auth/AuthContext.jsx'
import { downloadFile, getFilePreview } from '../../services/driveApi.js'
import Button from '../ui/Button.jsx'
import EmptyState from './EmptyState.jsx'
import ErrorState from './ErrorState.jsx'
import FileGrid from './FileGrid.jsx'
import FileTable from './FileTable.jsx'
import LoadingState from './LoadingState.jsx'
import StorageUsageCard from './StorageUsageCard.jsx'
import DeveloperFooter from '../ui/DeveloperFooter.jsx'

const FILTERS = [
  { id: 'all', label: 'All files' },
  { id: 'folders', label: 'Folders' },
  { id: 'documents', label: 'Documents' },
  { id: 'images', label: 'Images' },
]

const PREFERENCES_KEY = 'nexdrive-workspace-preferences'

const SORT_OPTIONS = [
  { id: 'name-asc', label: 'Name: A–Z' },
  { id: 'name-desc', label: 'Name: Z–A' },
  { id: 'date-desc', label: 'Date added: newest' },
  { id: 'date-asc', label: 'Date added: oldest' },
  { id: 'size-desc', label: 'File size: largest' },
  { id: 'size-asc', label: 'File size: smallest' },
]

const DEFAULT_PREFERENCES = {
  view: 'list',
  search: '',
  filter: 'all',
  sort: 'name-asc',
}

function loadPreferences() {
  try {
    const saved = JSON.parse(localStorage.getItem(PREFERENCES_KEY) || '{}')

    return {
      view: saved.view === 'grid' ? 'grid' : 'list',
      // Search is transient and must not carry over to another login session.
      search: '',
      filter: FILTERS.some((filter) => filter.id === saved.filter)
        ? saved.filter
        : 'all',
      sort: SORT_OPTIONS.some((option) => option.id === saved.sort)
        ? saved.sort
        : 'name-asc',
    }
  } catch {
    return DEFAULT_PREFERENCES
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

function sortItems(items, sort) {
  return [...items].sort((a, b) => {
    // Keep folders grouped before files, regardless of the selected sort.
    const aIsFolder = a.kind === 'FOLDER'
    const bIsFolder = b.kind === 'FOLDER'

    if (aIsFolder !== bIsFolder) {
      return aIsFolder ? -1 : 1
    }

    if (sort === 'name-asc' || sort === 'name-desc') {
      const result = (a.name || '').localeCompare(
        b.name || '',
        undefined,
        { numeric: true, sensitivity: 'base' }
      )
      return sort === 'name-asc' ? result : -result
    }

    if (sort === 'date-asc' || sort === 'date-desc') {
      const aDate = Date.parse(a.createAt) || 0
      const bDate = Date.parse(b.createAt) || 0
      return sort === 'date-asc' ? aDate - bDate : bDate - aDate
    }

    if (sort === 'size-asc' || sort === 'size-desc') {
      const aSize = Number(a.size) || 0
      const bSize = Number(b.size) || 0
      return sort === 'size-asc' ? aSize - bSize : bSize - aSize
    }

    return 0
  })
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
  onPermanentDelete,
  onRestore,
  onEmptyBin,
  onShowBin,
  onShowDrive,
  isBinView = false,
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

  const [preferences, setPreferences] = useState(loadPreferences)
  const [theme, setTheme] = useState(() => {
    try {
      return localStorage.getItem('nexdrive-theme') === 'dark' ? 'dark' : 'light'
    } catch {
      return 'light'
    }
  })

  useEffect(() => {
    try {
      localStorage.setItem('nexdrive-theme', theme)
    } catch {
      // Theme still applies for the current session.
    }
  }, [theme])

  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState('')
  const [folderDialog, setFolderDialog] = useState(false)
  const [folderName, setFolderName] = useState('')
  const [loggingOut, setLoggingOut] = useState(false)
  const [accountMenuOpen, setAccountMenuOpen] = useState(false)
  const [uploadNoticeDismissed, setUploadNoticeDismissed] = useState(false)
  const [preview, setPreview] = useState(null)
  const [deleteDialog, setDeleteDialog] = useState(null)

  const { view, search, filter: activeFilter, sort } = preferences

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

  const sortedItems = useMemo(
    () => sortItems(filteredItems, sort),
    [filteredItems, sort]
  )

  const notice = actionError || error

  const hasCustomPreferences =
    view !== DEFAULT_PREFERENCES.view ||
    search !== DEFAULT_PREFERENCES.search ||
    activeFilter !== DEFAULT_PREFERENCES.filter ||
    sort !== DEFAULT_PREFERENCES.sort

  useEffect(() => {
    try {
      // Persist layout preferences, but never persist the search query.
      const { search: _search, ...savedPreferences } = preferences
      localStorage.setItem(PREFERENCES_KEY, JSON.stringify(savedPreferences))
    } catch {
      // Preferences remain available for the current session.
    }
  }, [preferences])

  function updatePreference(key, value) {
    setPreferences((current) => ({
      ...current,
      [key]: value,
    }))
  }

  function resetPreferences() {
    setPreferences({ ...DEFAULT_PREFERENCES })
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

  useEffect(() => {
    return () => {
      if (preview?.url) URL.revokeObjectURL(preview.url)
    }
  }, [preview?.url])


async function openPreview(item) {
  setPreview({ item, status: 'loading' })

  try {
    const blob = await getFilePreview(item)
    const name = (item.name || '').toLowerCase()
    const declaredType = (item.mediaType || '').toLowerCase()
    const extension = name.includes('.') ? name.split('.').pop() : ''

    const extensionTypes = {
      pdf: 'application/pdf',
      png: 'image/png',
      jpg: 'image/jpeg',
      jpeg: 'image/jpeg',
      gif: 'image/gif',
      webp: 'image/webp',
      bmp: 'image/bmp',
      svg: 'image/svg+xml',
      txt: 'text/plain',
      csv: 'text/csv',
      json: 'application/json',
      md: 'text/markdown',
      xml: 'application/xml',
      log: 'text/plain',
    }

    const fallbackType = extensionTypes[extension] || ''
    const blobType = (blob.type || '').toLowerCase()

    const mediaType =
      declaredType && declaredType !== 'application/octet-stream'
        ? declaredType
        : blobType && blobType !== 'application/octet-stream'
          ? blobType
          : fallbackType

    const isPdf = mediaType === 'application/pdf'
    const isImage = mediaType.startsWith('image/')
    const isText =
      mediaType.startsWith('text/') ||
      mediaType === 'application/json' ||
      mediaType === 'application/xml'

    if (!isPdf && !isImage && !isText) {
      setPreview({
        item,
        status: 'unsupported',
        message: 'Preview is not available for this file type.',
      })
      return
    }

    if (isText) {
      const content = await blob.text()
      setPreview({
        item,
        status: 'ready',
        type: 'text',
        content,
      })
      return
    }

    // Give the preview Blob the correct MIME type.
    const previewBlob = new Blob([blob], { type: mediaType })
    const url = URL.createObjectURL(previewBlob)

    setPreview({
      item,
      status: 'ready',
      type: isPdf ? 'pdf' : 'image',
      url,
    })
  } catch (previewError) {
    setPreview({
      item,
      status: 'error',
      message: previewError.message || 'Unable to preview this file.',
    })
  }
}


  function closePreview() {
    setPreview(null)
  }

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

    if (!file || mutationLock.current) return

    // Upload failures are shown in the upload panel; they should not replace
    // the entire file explorer with the generic page-level error state.
    mutationLock.current = true
    setBusy(true)
    setActionError('')

    try {
      await onUpload(file)
    } catch {
      // DrivePage stores the specific upload message in uploadProgress.
    } finally {
      mutationLock.current = false
      setBusy(false)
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

  function removeItem(item) {
    setDeleteDialog({ item, mode: 'choose' })
  }

  function requestPermanentDelete(item) {
    setDeleteDialog({ item, mode: 'permanent' })
  }

  async function confirmMoveToBin() {
    const item = deleteDialog?.item
    if (!item) return
    await runAction(async () => {
      await onDelete(item)
      setDeleteDialog(null)
    })
  }

  async function confirmPermanentDelete() {
    const item = deleteDialog?.item
    if (!item) return
    await runAction(async () => {
      await onPermanentDelete(item)
      setDeleteDialog(null)
    })
  }

  async function confirmEmptyBin() {
    await runAction(async () => {
      await onEmptyBin()
      setDeleteDialog(null)
    })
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
    <div className="app-shell workspace-shell" data-theme={theme}>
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
            onChange={(event) => updatePreference('search', event.target.value)}
          />
          {search && (
            <button
              type="button"
              aria-label="Clear search"
              onClick={() => updatePreference('search', '')}
            >
              ×
            </button>
          )}
        </div>

        <button
          type="button"
          className="theme-toggle"
          onClick={() => setTheme((current) => current === 'dark' ? 'light' : 'dark')}
          aria-label={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
          aria-pressed={theme === 'dark'}
          title={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
          disabled={loggingOut}
        >
          {theme === 'dark' ? '☀' : '☾'}
        </button>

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
        {!isBinView && <Button
          className="new-button"
          onClick={() => {
            setFolderName('')
            setFolderDialog(true)
          }}
          disabled={busy || loggingOut}
        >
          <span className="new-plus" aria-hidden="true">＋</span>
          New folder
        </Button>}

        <div className="sidebar-section-label">WORKSPACE</div>

        <nav className="side-nav" aria-label="Main navigation">
          <button
            className={`nav-item ${!isBinView && !currentFolder ? 'active' : ''}`}
            onClick={onShowDrive}
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="m3.5 10 8.5-7 8.5 7v10a1 1 0 0 1-1 1h-15a1 1 0 0 1-1-1z" />
              <path d="M9 21v-7h6v7" />
            </svg>
            My Drive
          </button>
          <button
            className={`nav-item ${isBinView ? 'active' : ''}`}
            onClick={onShowBin}
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M4 7h16M9 7V4h6v3m-9 0 1 13h10l1-13M10 10v6m4-6v6" />
            </svg>
            Bin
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
              {isBinView ? 'RECENTLY DELETED' : currentFolder ? 'FOLDER' : 'YOUR FILES'}
            </span>
            <h1>{isBinView ? 'Bin' : currentFolder?.name || 'My Drive'}</h1>
          </div>

          <div className="workspace-actions">
            {isBinView && items.length > 0 && (
              <Button
                variant="secondary"
                onClick={() => setDeleteDialog({ item: null, mode: 'empty' })}
                disabled={busy || loggingOut}
              >
                Empty Bin
              </Button>
            )}
            <div className="view-switch" role="group" aria-label="File layout">
              <button
                className={view === 'list' ? 'selected' : ''}
                aria-label="List view"
                aria-pressed={view === 'list'}
                onClick={() => updatePreference('view', 'list')}
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M8 6h12M8 12h12M8 18h12M3.5 6h.1M3.5 12h.1M3.5 18h.1" />
                </svg>
              </button>
              <button
                className={view === 'grid' ? 'selected' : ''}
                aria-label="Grid view"
                aria-pressed={view === 'grid'}
                onClick={() => updatePreference('view', 'grid')}
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="3.5" y="3.5" width="7" height="7" rx="1" />
                  <rect x="13.5" y="3.5" width="7" height="7" rx="1" />
                  <rect x="3.5" y="13.5" width="7" height="7" rx="1" />
                  <rect x="13.5" y="13.5" width="7" height="7" rx="1" />
                </svg>
              </button>
            </div>

            {!isBinView && <Button
              variant="secondary"
              onClick={() => inputRef.current?.click()}
              disabled={busy || loggingOut || isUploading}
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M12 16V4m0 0L7.5 8.5M12 4l4.5 4.5M5 14v5.5h14V14" />
              </svg>
              Upload files
            </Button>}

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
          {isBinView && (
            <div className="bin-retention-note">
              Items are permanently deleted 30 days after they are moved to Bin.
            </div>
          )}
          <div className="file-filters" role="group" aria-label="Filter files">
            {FILTERS.map((filter) => (
              <button
                key={filter.id}
                className={
                  activeFilter === filter.id
                    ? 'filter-chip active'
                    : 'filter-chip'
                }
                onClick={() => updatePreference('filter', filter.id)}
                aria-pressed={activeFilter === filter.id}
              >
                {filter.label}
              </button>
            ))}

            <span className="filter-count">
              {sortedItems.length} {sortedItems.length === 1 ? 'item' : 'items'}
            </span>

            <label className="workspace-sort-label">
              <span>Sort</span>
              <select
                className="workspace-sort"
                aria-label="Sort files and folders"
                value={sort}
                onChange={(event) => updatePreference('sort', event.target.value)}
              >
                {SORT_OPTIONS.map((option) => (
                  <option key={option.id} value={option.id}>
                    {option.label}
                  </option>
                ))}
              </select>
            </label>

            {hasCustomPreferences && (
              <button
                type="button"
                className="workspace-reset"
                onClick={resetPreferences}
                title="Reset saved workspace preferences"
              >
                Reset
              </button>
            )}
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
            <EmptyState isBinView={isBinView} />
          ) : filteredItems.length === 0 ? (
            <div className="no-results">
              <h3>No matching files</h3>
              <p>Try another search or choose a different filter.</p>
              <button
                onClick={() => {
                  updatePreference('search', '')
                  updatePreference('filter', 'all')
                }}
              >
                Clear filters
              </button>
            </div>
          ) : view === 'grid' ? (
            <FileGrid
              items={sortedItems}
              onOpenFolder={onNavigate}
              onPreview={openPreview}
              onDownload={(item) => runAction(() => downloadFile(item))}
              onDelete={removeItem}
              onRestore={(item) => runAction(() => onRestore(item))}
              onPermanentDelete={requestPermanentDelete}
              isBinView={isBinView}
              busy={busy || loggingOut}
            />
          ) : (
            <FileTable
              items={sortedItems}
              onOpenFolder={onNavigate}
              onPreview={openPreview}
              onDownload={(item) => runAction(() => downloadFile(item))}
              onDelete={removeItem}
              onRestore={(item) => runAction(() => onRestore(item))}
              onPermanentDelete={requestPermanentDelete}
              isBinView={isBinView}
              busy={busy || loggingOut}
            />
          )}

          {busy && (
            <div className="busy-caption" role="status">
              Updating your drive…
            </div>
          )}
        </section>

        <DeveloperFooter />
      </main>

      {preview && (
        <div
          className="modal-backdrop preview-backdrop"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) closePreview()
          }}
        >
          <section
            className="file-preview-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="file-preview-title"
          >
            <header className="file-preview-header">
              <div className="file-preview-heading">
                <h2 id="file-preview-title" title={preview.item.name}>
                  {preview.item.name}
                </h2>
                <span>File preview</span>
              </div>
              <button
                type="button"
                className="file-preview-close"
                onClick={closePreview}
                aria-label="Close preview"
              >
                ×
              </button>
            </header>

            <div className="file-preview-body">
              {preview.status === 'loading' && (
                <div className="file-preview-message" role="status">
                  <span className="spinner" />
                  Loading preview…
                </div>
              )}
              {preview.status === 'error' && (
                <div className="file-preview-message" role="alert">
                  {preview.message}
                </div>
              )}
              {preview.status === 'unsupported' && (
                <div className="file-preview-message">
                  <p>{preview.message}</p>
                </div>
              )}
              {preview.status === 'ready' && preview.type === 'pdf' && (
                <object
                  className="file-preview-pdf"
                  data={preview.url}
                  type="application/pdf"
                  aria-label={`Preview of ${preview.item.name}`}
                >
                  <div className="file-preview-pdf-fallback">
                    <p>This browser cannot display the PDF inside NexDrive.</p>
                    <a href={preview.url} target="_blank" rel="noopener noreferrer">
                      Open PDF in a new tab
                    </a>
                  </div>
                </object>
              )}
              {preview.status === 'ready' && preview.type === 'image' && (
                <img
                  className="file-preview-image"
                  src={preview.url}
                  alt={preview.item.name}
                />
              )}
              {preview.status === 'ready' && preview.type === 'text' && (
                <pre className="file-preview-text">{preview.content}</pre>
              )}
            </div>

            <footer className="file-preview-footer">
              <span>{preview.item.name}</span>
            </footer>
          </section>
        </div>
      )}

      {deleteDialog && (
        <div
          className="modal-backdrop"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget && !busy) setDeleteDialog(null)
          }}
        >
          <section
            className="modal delete-confirmation-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="delete-dialog-title"
          >
            <div className="delete-dialog-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24">
                <path d="M4.5 7h15M9 7V4.5h6V7m-8.5 0 .8 13h9.4l.8-13M10 10.5v6m4-6v6" />
              </svg>
            </div>
            <h2 id="delete-dialog-title">
              {deleteDialog.mode === 'choose'
                ? 'Delete item'
                : deleteDialog.mode === 'empty'
                  ? 'Empty Bin?'
                  : 'Delete permanently?'}
            </h2>
            <p>
              {deleteDialog.mode === 'choose'
                ? `Choose what you want to do with “${deleteDialog.item?.name}”.`
                : deleteDialog.mode === 'empty'
                  ? 'All items in Bin will be permanently deleted. This action cannot be undone.'
                  : `“${deleteDialog.item?.name}” will be permanently deleted and cannot be recovered.`}
            </p>
            {deleteDialog.mode === 'choose' ? (
              <div className="delete-choice-list">
                <button type="button" className="delete-choice" onClick={confirmMoveToBin} disabled={busy}>
                  <span className="delete-choice-symbol">↘</span>
                  <span><strong>Move to Bin</strong><small>You can restore this item within 30 days.</small></span>
                  <span className="delete-choice-arrow">›</span>
                </button>
                <button type="button" className="delete-choice delete-choice-danger" onClick={() => setDeleteDialog({ ...deleteDialog, mode: 'permanent' })} disabled={busy}>
                  <span className="delete-choice-symbol">×</span>
                  <span><strong>Delete permanently</strong><small>This item cannot be recovered.</small></span>
                  <span className="delete-choice-arrow">›</span>
                </button>
              </div>
            ) : (
              <div className="modal-actions">
                <Button type="button" variant="quiet" onClick={() => setDeleteDialog(null)} disabled={busy}>Cancel</Button>
                <Button type="button" variant="danger" onClick={deleteDialog.mode === 'empty' ? confirmEmptyBin : confirmPermanentDelete} disabled={busy}>
                  {busy ? 'Deleting…' : deleteDialog.mode === 'empty' ? 'Empty Bin' : 'Delete permanently'}
                </Button>
              </div>
            )}
          </section>
        </div>
      )}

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
