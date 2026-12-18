export default function ItemActions({
  item,
  onPreview,
  onDownload,
  onDelete,
  onRestore,
  onPermanentDelete,
  isBinView = false,
  busy,
}) {
  const isFile = item.kind === 'FILE'

  return (
    <div className="row-actions">
      {!isBinView && isFile && (
        <button
          type="button"
          title="Preview file"
          aria-label={`Preview ${item.name}`}
          disabled={busy}
          onClick={() => onPreview(item)}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M2.5 12s3.4-6 9.5-6 9.5 6 9.5 6-3.4 6-9.5 6-9.5-6-9.5-6Z" />
            <circle cx="12" cy="12" r="2.5" />
          </svg>
        </button>
      )}
      {!isBinView && isFile && (
        <button
          type="button"
          title="Download file"
          aria-label={`Download ${item.name}`}
          disabled={busy}
          onClick={() => onDownload(item)}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 3.5v12m0 0 4.5-4.5M12 15.5 7.5 11M5 17v3h14v-3" />
          </svg>
        </button>
      )}
      {isBinView ? (
        <>
          <button
            type="button"
            title="Restore item"
            aria-label={`Restore ${item.name}`}
            disabled={busy}
            onClick={() => onRestore(item)}
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M4 11a8 8 0 1 1 2.2 5.5M4 5v6h6" />
              <path d="M12 8v4l2.5 1.5" />
            </svg>
          </button>
          <button
            type="button"
            title="Delete permanently"
            aria-label={`Delete ${item.name} permanently`}
            disabled={busy}
            onClick={() => onPermanentDelete(item)}
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M4.5 7h15M9 7V4.5h6V7m-8.5 0 .8 13h9.4l.8-13M10 10.5v6m4-6v6" />
            </svg>
          </button>
        </>
      ) : (
        <button
          type="button"
          title="Delete item"
          aria-label={`Delete ${item.name}`}
          disabled={busy}
          onClick={() => onDelete(item)}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M4.5 7h15M9 7V4.5h6V7m-8.5 0 .8 13h9.4l.8-13M10 10.5v6m4-6v6" />
          </svg>
        </button>
      )}
    </div>
  )
}
