import './DeveloperFooter.css'

export default function DeveloperFooter() {
  return (
    <footer className="developer-footer">
      <span>© {new Date().getFullYear()} NexDrive</span>
      <span className="developer-credit">
        Made with <span className="developer-heart" aria-label="love">♥</span> by{' '}
        <a href="https://github.com/harshal-269" target="_blank" rel="noreferrer">
          Harshal Darandale
        </a>
        <a
          className="developer-github-link"
          href="https://github.com/harshal-269"
          target="_blank"
          rel="noreferrer"
          aria-label="Harshal Darandale on GitHub"
          title="GitHub profile"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path fill="currentColor" d="M12 .9a11.1 11.1 0 0 0-3.51 21.63c.56.1.76-.24.76-.54v-2.08c-3.1.67-3.76-1.32-3.76-1.32-.5-1.28-1.23-1.62-1.23-1.62-1.01-.69.08-.68.08-.68 1.12.08 1.71 1.15 1.71 1.15.99 1.7 2.6 1.21 3.23.92.1-.72.39-1.21.7-1.49-2.48-.28-5.09-1.24-5.09-5.52 0-1.22.44-2.22 1.15-3-.12-.28-.5-1.42.11-2.96 0 0 .94-.3 3.05 1.15a10.6 10.6 0 0 1 5.55 0c2.11-1.45 3.05-1.15 3.05-1.15.61 1.54.23 2.68.11 2.96.72.78 1.15 1.78 1.15 3 0 4.29-2.61 5.23-5.1 5.51.4.35.75 1.03.75 2.08v3.05c0 .3.2.65.77.54A11.1 11.1 0 0 0 12 .9Z"/>
          </svg>
        </a>
      </span>
    </footer>
  )
}
