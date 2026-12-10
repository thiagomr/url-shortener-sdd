import type { AnalyticsSeries, DateRange, SessionUrl } from './types'

const series = (
  range: DateRange,
  points: Array<{ date: string; clicks: number }>,
  returningRate: number,
  changePercent: number,
): AnalyticsSeries => ({ range, points, returningRate, changePercent })

export function createPreviewAnalytics(): AnalyticsSeries[] {
  return [
    series('7d', [{ date: 'Today', clicks: 0 }], 0, 0),
    series('30d', [{ date: 'Today', clicks: 0 }], 0, 0),
    series('90d', [{ date: 'Today', clicks: 0 }], 0, 0),
  ]
}

export function getSeries(link: SessionUrl, range: DateRange) {
  return link.analytics.find((item) => item.range === range) ?? link.analytics[0]
}

export function matchesLink(link: SessionUrl, query: string, status: 'all' | SessionUrl['status']) {
  const normalized = query.trim().toLowerCase()
  const matchesSearch = !normalized || [link.shortCode, link.destination, link.name ?? '']
    .some((value) => value.toLowerCase().includes(normalized))
  return matchesSearch && (status === 'all' || link.status === status)
}
