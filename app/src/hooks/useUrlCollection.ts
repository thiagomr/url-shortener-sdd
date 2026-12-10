import { useState } from 'react'
import type { SessionUrl } from '../types'

export function useUrlCollection() {
  const [links, setLinks] = useState<SessionUrl[]>([])

  const addLink = (link: SessionUrl) => setLinks((current) => [link, ...current])

  return { links, addLink }
}
