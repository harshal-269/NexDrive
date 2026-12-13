import { useMemo, useRef, useState } from 'react'
import { downloadFile } from '../../services/driveApi.js'
import Button from '../ui/Button.jsx'
import EmptyState from './EmptyState.jsx'
import ErrorState from './ErrorState.jsx'
import FileGrid from './FileGrid.jsx'
import FileTable from './FileTable.jsx'
import LoadingState from './LoadingState.jsx'

const FILTERS = [
  { id: 'all', label: 'All files' },
  { id: 'folders', label: 'Folders' },
  { id: 'documents', label: 'Documents' },
  { id: 'images', label: 'Images' },
]

function matchesFilter(item, filter) {
  if (filter === 'all') return true
  if (filter === 'folders') return item.kind === 'FOLDER'
  if (item.kind === 'FOLDER') return false

  const name = item.name?.toLowerCase() || ''
  const mediaType = item.mediaType?.toLowerCase() || ''
  const extension = name.includes('.') ? name.split('.').pop() : ''

  if (filter === 'images') {
    return mediaType.startsWith('image/') || ['png', 'jpg', 'jpeg', 'gif', 'webp', 'svg', 'bmp'].includes(extension)
  }

  return mediaType.startsWith('text/') ||
    mediaType.includes('pdf') ||
    ['pdf', 'doc', 'docx', 'txt', 'rtf', 'xls', 'xlsx', 'ppt', 'pptx', 'csv'].includes(extension)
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
  error
}) {
  const inputRef = useRef(null)
  const mutationLock = useRef(false)

  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState('')
  const [folderDialog, setFolderDialog] = useState(false)
  const [folderName, setFolderName] = useState('')
  const [view, setView] = useState('grid')
  const [loggingOut, setLoggingOut] = useState(false)
  const [search, setSearch] = useState('')
  const [activeFilter, setActiveFilter] = useState('all')

  const notice = actionError || error
  const filteredItems = useMemo(() => {
    const query = search.trim().toLowerCase()
    return items.filter((item) =>
      matchesFilter(item, activeFilter) &&
      (!query || item.name?.toLowerCase().includes(query))
    )
  }, [items, search, activeFilter])

  async function runAction(action) {
    if (mutationLock.current) return

    mutationLock.current = true
    setBusy(true)
    setActionError('')

    try {
      await action()
    } catch (e) {
      setActionError(e.message)
    } finally {
      mutationLock.current = false
      setBusy(false)
    }
  }

  async function uploadSelected(event) {
    const file = event.target.files?.[0]
    event.target.value = ''

    if (file) await runAction(() => onUpload(file))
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
    await onLogout()
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <button className="brand" onClick={() => onNavigate(null)} aria-label="Go to My Drive">
          <span className="brand-mark" aria-hidden="true"><i /><i /><i /></span>
          <span className="brand-name">Nex<strong>Drive</strong></span>
        </button>
        <div className="header-center-label">Your Digital World, Safely Stored.</div>
        <button type="button" className="logout-button" onClick={handleLogout} disabled={loggingOut}>
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M10 17l5-5-5-5M15 12H3" /><path d="M12 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-6" /></svg>
          {loggingOut ? 'Signing out…' : 'Sign out'}
        </button>
      </header>

      <aside className="sidebar">
        <Button className="new-button" onClick={() => { setFolderName(''); setFolderDialog(true) }} disabled={busy || loggingOut}>
          <span className="new-plus" aria-hidden="true">＋</span>New folder
        </Button>
        <nav className="side-nav" aria-label="Main navigation">
          <button className={`nav-item ${currentFolder ? '' : 'active'}`} onClick={() => onNavigate(null)}>
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m3.5 10 8.5-7 8.5 7v10a1 1 0 0 1-1 1h-15a1 1 0 0 1-1-1z" /><path d="M9 21v-7h6v7" /></svg>
            My Drive
          </button>
          {currentFolder && <div className="folder-context"><span className="folder-context-icon">▰</span><span title={currentFolder.name}>{currentFolder.name}</span></div>}
        </nav>
        <div className="sidebar-tip">
          <span className="sidebar-tip-icon">✦</span>
          <strong>Your space. Your files.</strong>
          <span>Everything you need, right where you left it.</span>
        </div>
        <div className="sidebar-footer"><span className="sidebar-footer-icon">◇</span><span>NexDrive</span></div>
      </aside>

      <main className="main-content">
        <div className="breadcrumbs-row">
          <nav className="breadcrumbs" aria-label="Breadcrumb">
            <button onClick={() => onNavigate(null)}>My Drive</button>
            {folderStack.map((folder, index) => (
              <span className="breadcrumb-segment" key={folder.id}>
                <span aria-hidden="true">›</span>
                <button className={`crumb-button ${index === folderStack.length - 1 ? 'current-crumb' : ''}`} onClick={() => onNavigateToBreadcrumb(index)}>{folder.name}</button>
              </span>
            ))}
          </nav>
        </div>

        {!currentFolder && (
          <section className="dashboard-welcome">
            <div className="welcome-copy">
              <span className="welcome-eyebrow"><span /> YOUR PERSONAL CLOUD</span>
              <h1>Everything you need.<br /><em>All in one place.</em></h1>
              <p>Keep your files organised, accessible, and always within reach.</p>
              <div className="welcome-actions">
                <Button onClick={() => inputRef.current?.click()} disabled={busy || loggingOut}>
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 16V4m0 0L7.5 8.5M12 4l4.5 4.5M5 14v5.5h14V14" /></svg>
                  Upload a file
                </Button>
                <button className="welcome-secondary" onClick={() => { setFolderName(''); setFolderDialog(true) }}>＋ Create folder</button>
              </div>
            </div>
            <div className="welcome-art" aria-hidden="true">
              <div className="art-orbit orbit-one" /><div className="art-orbit orbit-two" />
              <div className="art-file file-back"><span>PDF</span><i /></div>
              <div className="art-file file-front"><span className="art-image-icon">▧</span><i /><i /><i /></div>
              <div className="art-cloud">✦</div>
            </div>
          </section>
        )}

        <div className="main-toolbar">
          <div className="toolbar-heading">
            <span className="section-kicker">{currentFolder ? 'FOLDER' : 'YOUR LIBRARY'}</span>
            <h2>{currentFolder?.name || 'My Drive'}</h2>
          </div>
          <div className="toolbar-actions">
            <div className="search-field">
              <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.8" cy="10.8" r="6.8" /><path d="m16 16 4.5 4.5" /></svg>
              <input aria-label="Search files and folders" placeholder="Search your files..." value={search} onChange={(event) => setSearch(event.target.value)} />
              {search && <button type="button" aria-label="Clear search" onClick={() => setSearch('')}>×</button>}
            </div>
            <div className="view-switch" role="group" aria-label="File layout">
              <button className={view === 'list' ? 'selected' : ''} aria-label="List view" aria-pressed={view === 'list'} onClick={() => setView('list')}>
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M8 6h12M8 12h12M8 18h12M3.5 6h.1M3.5 12h.1M3.5 18h.1" /></svg>
              </button>
              <button className={view === 'grid' ? 'selected' : ''} aria-label="Grid view" aria-pressed={view === 'grid'} onClick={() => setView('grid')}>
                <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3.5" y="3.5" width="7" height="7" rx="1" /><rect x="13.5" y="3.5" width="7" height="7" rx="1" /><rect x="3.5" y="13.5" width="7" height="7" rx="1" /><rect x="13.5" y="13.5" width="7" height="7" rx="1" /></svg>
              </button>
            </div>
            <Button variant="secondary" onClick={() => inputRef.current?.click()} disabled={busy || loggingOut}>
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 16V4m0 0L7.5 8.5M12 4l4.5 4.5M5 14v5.5h14V14" /></svg>
              Upload
            </Button>
            <input ref={inputRef} className="visually-hidden" type="file" onChange={uploadSelected} />
          </div>
        </div>

        <section className="content-card" aria-label="Files and folders">
          <div className="file-filters" role="group" aria-label="Filter files">
            {FILTERS.map((filter) => (
              <button key={filter.id} className={activeFilter === filter.id ? 'filter-chip active' : 'filter-chip'} onClick={() => setActiveFilter(filter.id)} aria-pressed={activeFilter === filter.id}>{filter.label}</button>
            ))}
            <span className="filter-count">{filteredItems.length} {filteredItems.length === 1 ? 'item' : 'items'}</span>
          </div>

          {notice && <ErrorState message={notice} onRetry={() => { setActionError(''); onRefresh() }} />}
          {loading ? <LoadingState /> : !notice && items.length === 0 ? <EmptyState /> : !notice && filteredItems.length === 0 ? (
            <div className="no-results"><span>⌕</span><h3>No matching files</h3><p>Try another search or choose a different filter.</p><button onClick={() => { setSearch(''); setActiveFilter('all') }}>Clear filters</button></div>
          ) : !notice && (
            view === 'grid'
              ? <FileGrid items={filteredItems} onOpenFolder={onNavigate} onDownload={(item) => runAction(() => downloadFile(item))} onDelete={removeItem} busy={busy || loggingOut} />
              : <FileTable items={filteredItems} onOpenFolder={onNavigate} onDownload={(item) => runAction(() => downloadFile(item))} onDelete={removeItem} busy={busy || loggingOut} />
          )}
          {busy && <div className="busy-caption" role="status">Working with Drive-Service…</div>}
        </section>

        <footer className="page-footer"><span>© NexDrive</span><span>Your files are served securely from your personal drive.</span></footer>
      </main>

      {folderDialog && (
        <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setFolderDialog(false) }}>
          <form className="modal" role="dialog" aria-modal="true" aria-labelledby="folder-modal-title" onSubmit={submitFolder}>
            <div className="modal-icon"><span>＋</span></div>
            <h2 id="folder-modal-title">Create a new folder</h2>
            <p>Create a folder in {currentFolder?.name || 'My Drive'}.</p>
            <label className="field-label" htmlFor="folder-name">Folder name</label>
            <input autoFocus id="folder-name" className="text-field" value={folderName} onChange={(event) => setFolderName(event.target.value)} maxLength={255} required />
            <div className="modal-actions">
              <Button type="button" variant="quiet" onClick={() => setFolderDialog(false)}>Cancel</Button>
              <Button type="submit" disabled={!folderName.trim() || busy}>{busy ? 'Creating…' : 'Create folder'}</Button>
            </div>
          </form>
        </div>
      )}
    </div>
  )
}
