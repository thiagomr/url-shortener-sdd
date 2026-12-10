export type DateRange = '7d' | '30d' | '90d'
export type LinkStatus = 'active' | 'expired'

export type AnalyticsPoint = { date: string; clicks: number }

export type AnalyticsSeries = { points: AnalyticsPoint[]; totalClicks: number }

export type SessionUrl = {
  id: string
  shortCode: string
  shortUrl: string
  destination: string
  name?: string
  status: LinkStatus
  createdAt: string
  clicks: number
}
