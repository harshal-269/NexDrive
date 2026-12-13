
import { useEffect, useState } from 'react'
import { getStorageUsage } from '../../services/driveApi.js'

function formatBytes(bytes) {
  if (bytes === 0) return '0 MB'

  const mb = bytes / (1024 * 1024)
  return mb >= 1 ? `${mb.toFixed(1)} MB` : `${(bytes / 1024).toFixed(0)} KB`
}

export default function StorageUsageCard() {
  const [usage, setUsage] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true

    getStorageUsage()
      .then((data) => {
        if (active) setUsage(data)
      })
      .catch((err) => {
        if (active) setError(err.message || 'Unknown API error')
      })

    return () => {
      active = false
    }
  }, [])

  if (error) {
    return (
      <div className="storage-card">
        <div className="storage-card-heading">Storage</div>
        <p className="storage-card-message" title={error}>
          {error}
        </p>
      </div>
    )
  }

  if (!usage) {
    return (
      <div className="storage-card">
        <div className="storage-card-heading">Storage</div>
        <p className="storage-card-message">Loading usage...</p>
      </div>
    )
  }

  const percentage = Math.min(100, Math.max(0, usage.usagePercentage))

  return (
    <div className="storage-card">
      <div className="storage-card-top">
        <span className="storage-card-heading">Storage</span>
        <span className="storage-card-icon">▤</span>
      </div>

      <div
        className="storage-progress-track"
        role="progressbar"
        aria-label="Storage used"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={Math.round(percentage)}
      >
        <div
          className="storage-progress-fill"
          style={{ width: `${percentage}%` }}
        />
      </div>

      <div className="storage-card-values">
        <strong>{formatBytes(usage.usedBytes)} used</strong>
        <span>{formatBytes(usage.quotaBytes)} total</span>
      </div>

      <p className="storage-card-available">
        {formatBytes(usage.availableBytes)} available
      </p>
    </div>
  )
}
