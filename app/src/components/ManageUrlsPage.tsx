import { useMemo, useState } from 'react'
import { matchesLink } from '../data'
import { useClipboardFeedback } from '../hooks/useClipboardFeedback'
import type { DateRange, LinkStatus, SessionUrl } from '../types'
import { AnalyticsPanel } from './AnalyticsPanel'
import { SummaryCard } from './SummaryCard'

type Props = { links: SessionUrl[]; onCreate: () => void; onRefresh: () => void; isLoading: boolean; error: string }

export function ManageUrlsPage({ links, onCreate, onRefresh, isLoading, error }: Props) {
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState<'all' | LinkStatus>('all')
  const [selectedId, setSelectedId] = useState(links[0]?.id ?? '')
  const [range, setRange] = useState<DateRange>('7d')
  const { copiedId, copyLink } = useClipboardFeedback()
  const filtered = useMemo(() => links.filter((link) => matchesLink(link, query, status)), [links, query, status])
  const effectiveSelectedId = links.some((link) => link.id === selectedId) ? selectedId : links[0]?.id
  const selected = links.find((link) => link.id === effectiveSelectedId) ?? filtered[0]
  const totalClicks = links.reduce((total, link) => total + link.clicks, 0)

  return (
    <>
      <div className="page-heading manage-heading"><div><p className="eyebrow">Manage URLs</p><h1>Manage your links</h1><p>Track, search, and understand your shared links.</p></div><button className="primary-button" type="button" onClick={onCreate}>Create URL</button></div>
      {isLoading && <p role="status">Loading links...</p>}
      {error && !isLoading && <section className="card empty-state" role="alert"><h2>Links could not be loaded</h2><p>{error}</p><button className="secondary-button" type="button" onClick={onRefresh}>Retry</button></section>}
      {!isLoading && !error && <section className="summary-grid" aria-label="Link summary"><SummaryCard label="Total links" value={links.length.toString()} /><SummaryCard label="Total clicks" value={totalClicks.toLocaleString()} /><SummaryCard label="Click rate" value="Available" caption="Click totals are eventual" /></section>}
      {!isLoading && !error && (links.length === 0 ? <section className="card empty-state"><h2>No links yet</h2><p>Create your first short URL to start managing links.</p><button className="primary-button" type="button" onClick={onCreate}>Create your first URL</button></section> : <><section className="toolbar" aria-label="Link filters"><label className="search-field"><span className="sr-only">Search links</span><input type="search" placeholder="Search links..." value={query} onChange={(event) => setQuery(event.target.value)} /></label><label><span className="sr-only">Filter by status</span><select value={status} onChange={(event) => setStatus(event.target.value as 'all' | LinkStatus)}><option value="all">All status</option><option value="active">Active</option><option value="expired">Expired</option></select></label><button className="secondary-button" type="button" onClick={onRefresh}>Refresh</button></section><LinkList links={filtered} selectedId={selected?.id} copiedId={copiedId} onSelect={setSelectedId} onCopy={copyLink} />{selected && <AnalyticsPanel link={selected} range={range} onRangeChange={setRange} />}</>)}
      <p className="sr-only" role="status" aria-live="polite">{copiedId === 'error' ? 'Short link could not be copied.' : copiedId ? 'Short link copied.' : ''}</p>
    </>
  )
}

function LinkList({ links, selectedId, copiedId, onSelect, onCopy }: { links: SessionUrl[]; selectedId?: string; copiedId: string; onSelect: (id: string) => void; onCopy: (id: string, code: string, shortUrl: string) => void }) {
  if (links.length === 0) return <section className="links-table-wrap"><p className="empty-filter">No links match your search. Try another search or filter.</p></section>
  return <section className="links-table-wrap"><table className="links-table"><caption className="sr-only">Shortened URLs</caption><thead><tr><th>Short link</th><th>Name / destination</th><th>Clicks</th><th>Created</th><th>Actions</th></tr></thead><tbody>{links.map((link) => <LinkRow key={link.id} link={link} selected={link.id === selectedId} copied={copiedId === link.id} onSelect={() => onSelect(link.id)} onCopy={() => onCopy(link.id, link.shortCode, link.shortUrl)} />)}</tbody></table><div className="mobile-links">{links.map((link) => <LinkCard key={link.id} link={link} selected={link.id === selectedId} copied={copiedId === link.id} onSelect={() => onSelect(link.id)} onCopy={() => onCopy(link.id, link.shortCode, link.shortUrl)} />)}</div></section>
}

function LinkRow({ link, selected, copied, onSelect, onCopy }: { link: SessionUrl; selected: boolean; copied: boolean; onSelect: () => void; onCopy: () => void }) {
  return <tr className={selected ? 'selected-row' : ''} aria-selected={selected}><td><button className="link-select" type="button" onClick={onSelect}><span className="selection-indicator" aria-hidden="true" /><code>/{link.shortCode}</code></button></td><td><button className="destination-cell" type="button" onClick={onSelect}><strong>{link.name ?? 'Unnamed link'}</strong><span title={link.destination}>{link.destination}</span></button></td><td>{link.clicks.toLocaleString()}</td><td>{new Date(link.createdAt).toLocaleDateString(undefined, { month: 'short', day: '2-digit' })}</td><td><button className="copy-button" type="button" onClick={onCopy} aria-label={`Copy ${link.shortCode}`}>{copied ? 'Copied' : 'Copy'}</button></td></tr>
}

function LinkCard({ link, selected, copied, onSelect, onCopy }: { link: SessionUrl; selected: boolean; copied: boolean; onSelect: () => void; onCopy: () => void }) {
  return <article className={`link-card ${selected ? 'selected-row' : ''}`}><button className="destination-cell" type="button" onClick={onSelect}><span className="selection-indicator" aria-hidden="true" /><code>/{link.shortCode}</code><strong>{link.name ?? 'Unnamed link'}</strong><span title={link.destination}>{link.destination}</span></button><div className="card-meta"><span>{link.clicks.toLocaleString()} clicks</span><span>{new Date(link.createdAt).toLocaleDateString(undefined, { month: 'short', day: '2-digit' })}</span><button className="copy-button" type="button" onClick={onCopy}>{copied ? 'Copied' : 'Copy'}</button></div></article>
}
