import type { SessionUrl } from './types'

export function matchesLink(link: SessionUrl, query: string, status: 'all' | SessionUrl['status']) {
  const normalized = query.trim().toLowerCase()
  const matchesSearch = !normalized || [link.shortCode, link.destination, link.name ?? '']
    .some((value) => value.toLowerCase().includes(normalized))
  return matchesSearch && (status === 'all' || link.status === status)
}
