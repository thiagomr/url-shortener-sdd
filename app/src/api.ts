export type CreateUrlRequest = {
  destination: string
  expiresAt: string | null
  alias: string | null
  name: string | null
}

export type CreateUrlResponse = {
  code: string
  shortUrl: string
  destination: string
  name: string | null
  createdAt: string
  expiresAt: string | null
}

export type RecentLink = CreateUrlResponse & { clicks: number }
export type RecentLinksResponse = { items: RecentLink[]; total: number }
export type AnalyticsResponse = {
  code: string
  totalClicks: number
  daily: Array<{ day: string; clicks: number }>
}

export class ApiError extends Error {
  readonly status: number

  constructor(message: string, status = 0) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL as string | undefined)
  ?? `http://${window.location.hostname}:8080`

export async function createShortUrl(request: CreateUrlRequest): Promise<CreateUrlResponse> {
  let response: Response
  try {
    response = await fetch(`${apiBaseUrl.replace(/\/$/, '')}/urls`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(request),
    })
  } catch {
    throw new ApiError('We could not reach the URL service. Check your connection and try again.')
  }

  if (!response.ok) {
    throw new ApiError('The URL could not be created. Please try again.', response.status)
  }

  try {
    const data: unknown = await response.json()
    if (!data || typeof data !== 'object'
      || typeof (data as { code?: unknown }).code !== 'string'
      || typeof (data as { shortUrl?: unknown }).shortUrl !== 'string'
      || typeof (data as { createdAt?: unknown }).createdAt !== 'string') {
      throw new Error('Invalid response')
    }
    const result = data as Partial<CreateUrlResponse>
    return {
      code: result.code!,
      shortUrl: result.shortUrl!,
      destination: typeof result.destination === 'string' ? result.destination : request.destination,
      name: typeof result.name === 'string' ? result.name : null,
      createdAt: result.createdAt!,
      expiresAt: typeof result.expiresAt === 'string' ? result.expiresAt : null,
    }
  } catch {
    throw new ApiError('The URL service returned an invalid response.')
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return Boolean(value) && typeof value === 'object'
}

function parseError(status: number) {
  return new ApiError(status ? `The URL service returned an error (${status}). Please try again.` : 'The URL service is unavailable. Please try again.', status)
}

async function getJson(path: string): Promise<unknown> {
  let response: Response
  try {
    response = await fetch(`${apiBaseUrl.replace(/\/$/, '')}${path}`)
  } catch {
    throw parseError(0)
  }
  if (!response.ok) throw parseError(response.status)
  try {
    return await response.json()
  } catch {
    throw new ApiError('The URL service returned an invalid response.')
  }
}

export async function fetchRecentLinks(limit = 20, offset = 0): Promise<RecentLinksResponse> {
  const data = await getJson(`/urls?limit=${limit}&offset=${offset}`)
  if (!isRecord(data) || !Array.isArray(data.items) || typeof data.total !== 'number') {
    throw new ApiError('The URL service returned an invalid links response.')
  }
  const items = data.items.map((item): RecentLink => {
    if (!isRecord(item) || typeof item.code !== 'string' || typeof item.shortUrl !== 'string'
      || typeof item.destination !== 'string' || typeof item.createdAt !== 'string'
      || typeof item.clicks !== 'number'
      || (item.name !== undefined && item.name !== null && typeof item.name !== 'string')) {
      throw new ApiError('The URL service returned an invalid links response.')
    }
    return {
      code: item.code,
      shortUrl: item.shortUrl,
      destination: item.destination,
      name: typeof item.name === 'string' ? item.name : null,
      createdAt: item.createdAt,
      expiresAt: typeof item.expiresAt === 'string' ? item.expiresAt : null,
      clicks: item.clicks,
    }
  })
  return { items, total: data.total }
}

export async function fetchAnalytics(code: string, from: string, to: string): Promise<AnalyticsResponse> {
  const data = await getJson(`/${encodeURIComponent(code)}/analytics?from=${from}&to=${to}`)
  if (!isRecord(data) || data.code !== code || typeof data.totalClicks !== 'number'
    || (data.daily !== undefined && !Array.isArray(data.daily))) {
    throw new ApiError('The URL service returned an invalid analytics response.')
  }
  const daily = (data.daily ?? []).map((item) => {
    if (!isRecord(item) || typeof item.day !== 'string' || typeof item.clicks !== 'number') {
      throw new ApiError('The URL service returned an invalid analytics response.')
    }
    return { day: item.day, clicks: item.clicks }
  })
  return { code, totalClicks: data.totalClicks, daily }
}
