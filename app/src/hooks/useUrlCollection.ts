import { useCallback, useEffect, useRef, useState } from 'react'
import { fetchRecentLinks, type RecentLink } from '../api'
import type { SessionUrl } from '../types'

function toSessionUrl(link: RecentLink): SessionUrl {
  return {
    id: link.code,
    shortCode: link.code,
    shortUrl: link.shortUrl,
    destination: link.destination,
    name: link.name ?? undefined,
    status: link.expiresAt && new Date(link.expiresAt) <= new Date() ? 'expired' : 'active',
    createdAt: link.createdAt,
    clicks: link.clicks,
  }
}

export function useUrlCollection() {
  const [links, setLinks] = useState<SessionUrl[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')
  const requestId = useRef(0)

  const refresh = useCallback(async () => {
    const currentRequest = ++requestId.current
    setIsLoading(true)
    setError('')
    try {
      const response = await fetchRecentLinks()
      if (currentRequest === requestId.current) setLinks(response.items.map(toSessionUrl))
    } catch (caught) {
      if (currentRequest === requestId.current) setError(caught instanceof Error ? caught.message : 'Links could not be loaded.')
    } finally {
      if (currentRequest === requestId.current) setIsLoading(false)
    }
  }, [])

  useEffect(() => {
    const task = Promise.resolve().then(refresh)
    return () => { void task }
  }, [refresh])

  const addLink = (link: SessionUrl) => setLinks((current) => [link, ...current.filter((item) => item.id !== link.id)])

  return { links, addLink, refresh, isLoading, error }
}
