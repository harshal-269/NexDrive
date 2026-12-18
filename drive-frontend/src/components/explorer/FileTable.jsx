import FileTypeIcon from './FileTypeIcon.jsx'
import ItemActions from './ItemActions.jsx'
import { formatBytes, formatDate } from '../../utils/format.js'

export default function FileTable({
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
    <div className="table-wrap">
      <table className="file-table">
        <thead>
          <tr>
            <th className="name-column">Name</th>
            <th>Type</th>
            <th>File size</th>
            <th>{isBinView ? 'Deleted on' : 'Date added'}</th>
            <th className="actions-column">
              <span className="visually-hidden">Actions</span>
            </th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => {
            const folder = item.kind === 'FOLDER'
            const fileType = folder
              ? 'Folder'
              : item.mediaType?.split('/').pop()?.toUpperCase() || 'File'

            return (
              <tr key={item.id}>
                <td>
                  <div className="name-cell">
                    <FileTypeIcon item={item} />
                    {folder && !isBinView ? (
                      <button
                        type="button"
                        className="name-button"
                        onClick={() => onOpenFolder(item)}
                        title={item.name}
                      >
                        {item.name}
                      </button>
                    ) : !isBinView ? (
                      <button
                        type="button"
                        className="name-button file-preview-trigger"
                        onClick={() => onPreview(item)}
                        title={`Preview ${item.name}`}
                        disabled={busy}
                      >
                        {item.name}
                      </button>
                    ) : (
                      <span className="name-button">{item.name}</span>
                    )}
                  </div>
                </td>
                <td><span className="type-label">{fileType}</span></td>
                <td className="muted-cell">
                  {folder ? '—' : formatBytes(item.size)}
                </td>
                <td className="muted-cell">{formatDate(isBinView ? item.deletedAt : item.createAt)}</td>
                <td>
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
                </td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}
