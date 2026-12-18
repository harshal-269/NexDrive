export default function EmptyState({ isBinView = false }) {
  return (
    <div className="state-panel empty-state">
      <div className="empty-art">
        <div className="empty-sheet"><span /><span /><span /></div>
        <i>{isBinView ? '⌑' : '✦'}</i>
      </div>
      <h2>{isBinView ? 'Bin is empty' : 'This folder is empty'}</h2>
      <p>
        {isBinView
          ? 'Items you move to Bin will appear here for up to 30 days.'
          : 'Files and folders you add will appear here.'}
      </p>
    </div>
  )
}
