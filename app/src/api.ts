export type CreateUrlRequest = {
  destination: string
  expiresAt: string | null
  alias: string | null
}

export type CreateUrlResponse = {
  code: string
  shortUrl: string
  destination: string
  expiresAt: string | null
}

export class ApiError extends Error {
  readonly status: number

  constructor(message: string, status = 0) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL as string | undefined)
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
      || typeof (data as { shortUrl?: unknown }).shortUrl !== 'string') {
      throw new Error('Invalid response')
    }
    const result = data as Partial<CreateUrlResponse>
    return {
      code: result.code!,
      shortUrl: result.shortUrl!,
      destination: typeof result.destination === 'string' ? result.destination : request.destination,
      expiresAt: typeof result.expiresAt === 'string' ? result.expiresAt : null,
    }
  } catch {
    throw new ApiError('The URL service returned an invalid response.')
  }
}
