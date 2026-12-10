import { useRef, useState, type FormEvent } from 'react'
import { ApiError, createShortUrl, type CreateUrlResponse } from '../api'
import { createPreviewAnalytics } from '../data'
import { useClipboardFeedback } from '../hooks/useClipboardFeedback'
import { getShortUrl } from '../utils/clipboard'
import type { SessionUrl } from '../types'

type Props = { links: SessionUrl[]; onCreated: (link: SessionUrl) => void; onManage: () => void }

export function CreateUrlPage({ links, onCreated, onManage }: Props) {
  const destinationRef = useRef<HTMLInputElement>(null)
  const successRef = useRef<HTMLDivElement>(null)
  const [destination, setDestination] = useState('')
  const [name, setName] = useState('')
  const [error, setError] = useState('')
  const [result, setResult] = useState<CreateUrlResponse | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const { copiedId, copyLink } = useClipboardFeedback()

  const validate = () => {
    try {
      const value = new URL(destination)
      if (!['http:', 'https:'].includes(value.protocol)) throw new Error()
      return ''
    } catch {
      return destination.trim() ? 'Use a complete URL, including https://.' : 'Enter a URL to continue.'
    }
  }

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    const validationError = validate()
    if (validationError) {
      setError(validationError)
      destinationRef.current?.focus()
      return
    }
    setError('')
    setIsSubmitting(true)
    try {
      const response = await createShortUrl({ destination: destination.trim(), expiresAt: null, alias: null })
      setResult(response)
      onCreated({
        id: `${response.code}-${Date.now()}`,
        shortCode: response.code,
        destination: response.destination,
        name: name.trim() || undefined,
        status: 'active',
        createdAt: new Date().toISOString().slice(0, 10),
        clicks: 0,
        analytics: createPreviewAnalytics(),
      })
      window.setTimeout(() => successRef.current?.focus(), 0)
    } catch (caught) {
      setError(caught instanceof ApiError ? caught.message : 'Something went wrong. Please try again.')
    } finally {
      setIsSubmitting(false)
    }
  }

  const reset = () => {
    setDestination('')
    setName('')
    setError('')
    setResult(null)
    window.setTimeout(() => destinationRef.current?.focus(), 0)
  }

  return (
    <div className="create-page">
      <section className="page-heading"><p className="eyebrow">Create URL</p><h1>Create a short URL</h1><p>Turn a long link into something easy to share.</p></section>
      <section className="card create-card">
        <form onSubmit={submit} noValidate aria-describedby={error ? 'form-error' : undefined}>
          <div className="field"><label htmlFor="destination">Destination URL <span aria-hidden="true">*</span></label><input ref={destinationRef} id="destination" type="url" value={destination} onChange={(event) => setDestination(event.target.value)} onBlur={() => destination && setError(validate())} placeholder="https://example.com/your-long-url" aria-invalid={Boolean(error)} aria-describedby="destination-help form-error" disabled={isSubmitting || Boolean(result)} /><span id="destination-help" className="helper">Paste the full URL you want to redirect visitors to.</span></div>
          <div className="field"><label htmlFor="link-name">Link name <span className="muted">(optional)</span></label><input id="link-name" type="text" value={name} onChange={(event) => setName(event.target.value)} placeholder="e.g. Spring campaign" disabled={isSubmitting || Boolean(result)} /></div>
          {error && <div id="form-error" className="error-message" role="alert">{error} {!result && <button type="submit" className="inline-action" disabled={isSubmitting}>Retry</button>}</div>}
          {!result && <button className="primary-button submit-button" type="submit" disabled={isSubmitting}>{isSubmitting ? 'Creating...' : 'Shorten URL'}</button>}
        </form>
        {result && <div className="success-panel" ref={successRef} tabIndex={-1} aria-labelledby="success-title"><p className="success-icon" aria-hidden="true">✓</p><h2 id="success-title">Your short URL is ready</h2><p>Share this link anywhere.</p><div className="result-row"><code>{getShortUrl(result.code)}</code><button className="secondary-button" type="button" onClick={() => copyLink('result', result.code)}>{copiedId === 'result' ? 'Copied' : 'Copy link'}</button></div>{copiedId === 'error' && <p className="error-message" role="alert">Clipboard access is unavailable. You can select and copy the link above.</p>}<p className="destination-preview">Redirects to: <span title={result.destination}>{result.destination}</span></p><button className="text-button" type="button" onClick={reset}>Create another</button></div>}
      </section>
      <section className="recent-section"><div className="section-heading"><h2>Recent links</h2><button className="text-button" type="button" onClick={onManage}>View all links →</button></div>{links.length > 0 && <div className="recent-list">{links.slice(0, 2).map((link) => <button className="recent-link" type="button" key={link.id} onClick={onManage}><code>/{link.shortCode}</code><span>{link.name ?? 'Unnamed link'}</span><span className="muted">{link.clicks} clicks</span></button>)}</div>}</section>
      <p className="sr-only" role="status" aria-live="polite">{copiedId === 'result' ? 'Short link copied.' : copiedId === 'error' ? 'Short link could not be copied.' : ''}</p>
    </div>
  )
}
