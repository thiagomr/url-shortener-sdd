import { useState } from 'react'
import { copyText, getShortUrl } from '../utils/clipboard'

export function useClipboardFeedback() {
  const [copiedId, setCopiedId] = useState('')

  const copyLink = async (id: string, code: string) => {
    try {
      await copyText(getShortUrl(code))
      setCopiedId(id)
      window.setTimeout(() => setCopiedId(''), 1800)
    } catch {
      setCopiedId('error')
    }
  }

  return { copiedId, copyLink }
}
