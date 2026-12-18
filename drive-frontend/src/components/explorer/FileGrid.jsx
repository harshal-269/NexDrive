
import FileTypeIcon from './FileTypeIcon.jsx'
import ItemActions from './ItemActions.jsx'
import { formatBytes, formatDate } from '../../utils/format.js'

export default function FileGrid({
  items,
  onOpenFolder,
  onPreview,
  onDownload,
  onDelete,
  onRestore,
  onPermanentDelete,
  isBinView = false,
  busy,
}) {
  return (
    <div className="file-grid">
      {items.map((item) => {
        const folder = item.kind === 'FOLDER'

        return (
          <article className="file-card" key={item.id}>
            <div className="file-card-top">
              <FileTypeIcon item={item} large />

              <ItemActions
                item={item}
                onPreview={onPreview}
                onDownload={onDownload}
                onDelete={onDelete}
                onRestore={onRestore}
                onPermanentDelete={onPermanentDelete}
                isBinView={isBinView}
                busy={busy}
              />
            </div>

            {folder && !isBinView ? (
              <button
                type="button"
                className="file-card-name folder-link"
                onClick={() => onOpenFolder(item)}
                title={item.name}
              >
                {item.name}
              </button>
            ) : (
              <div className="file-card-name" title={item.name}>
                {item.name}
              </div>
            )}

            <div className="file-card-detail">
              <span>{folder ? 'Folder' : formatBytes(item.size)}</span>
              <span aria-hidden="true">·</span>
              <span>{formatDate(isBinView ? item.deletedAt : item.createAt)}</span>
            </div>
          </article>
        )
      })}
    </div>
  )
}
