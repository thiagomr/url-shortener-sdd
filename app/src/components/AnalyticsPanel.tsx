import { useEffect, useMemo, useState } from 'react'
import { fetchAnalytics } from '../api'
import type { DateRange, SessionUrl } from '../types'
import { SummaryCard } from './SummaryCard'
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'

type Props = { link: SessionUrl; range: DateRange; onRangeChange: (range: DateRange) => void }
type DailyPoint = { date: string; clicks: number }

function dateRangeDays(range: DateRange) {
  return range === '7d' ? 7 : range === '30d' ? 30 : 90
}

function formatDay(date: string, options: Intl.DateTimeFormatOptions = { month: 'short', day: 'numeric' }) {
  return new Intl.DateTimeFormat(undefined, { ...options, timeZone: 'UTC' }).format(new Date(`${date}T00:00:00Z`))
}

function buildDailyPoints(range: DateRange, daily: DailyPoint[]) {
  const days = dateRangeDays(range)
  const end = new Date()
  end.setUTCHours(0, 0, 0, 0)
  const values = new Map(daily.map((point) => [point.date.slice(0, 10), point.clicks]))
  return Array.from({ length: days }, (_, index) => {
    const date = new Date(end)
    date.setUTCDate(end.getUTCDate() - days + index + 1)
    const key = date.toISOString().slice(0, 10)
    return { date: key, clicks: values.get(key) ?? 0 }
  })
}

export function AnalyticsPanel({ link, range, onRangeChange }: Props) {
  const [current, setCurrent] = useState<{ points: Array<{ date: string; clicks: number }>; totalClicks: number } | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  useEffect(() => {
    const controller = new AbortController()
    const end = new Date()
    const start = new Date(end)
    start.setUTCDate(end.getUTCDate() - (range === '7d' ? 6 : range === '30d' ? 29 : 89))
    const task = Promise.resolve().then(() => {
      setLoading(true)
      setError('')
      return fetchAnalytics(link.shortCode, start.toISOString().slice(0, 10), end.toISOString().slice(0, 10))
    })
    void task
      .then((response) => {
        if (!controller.signal.aborted) setCurrent({
          totalClicks: response.totalClicks,
          points: buildDailyPoints(range, response.daily.map((point) => ({ date: point.day, clicks: point.clicks }))),
        })
      })
      .catch((caught) => { if (!controller.signal.aborted) setError(caught instanceof Error ? caught.message : 'Analytics could not be loaded.') })
      .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
  }, [link.shortCode, range])
  const points = useMemo(() => current?.points ?? [], [current])
  const chart = useMemo(() => {
    const peak = points.reduce((best, point) => point.clicks > best.clicks ? point : best, points[0])
    return { peak, hasClicks: points.some((point) => point.clicks > 0) }
  }, [points])

  return (
    <section className="analytics-panel" aria-labelledby="analytics-title">
      <div className="analytics-heading">
        <div>
          <p className="eyebrow">Selected link</p>
          <h2 id="analytics-title">{link.name ?? link.shortCode}</h2>
          <p className="destination-preview" title={link.destination}>{link.destination}</p>
        </div>
        <div className="range-controls" role="group" aria-label="Analytics date range">
          {(['7d', '30d', '90d'] as DateRange[]).map((option) => (
            <button key={option} className={range === option ? 'range-button active' : 'range-button'} type="button" aria-pressed={range === option} onClick={() => onRangeChange(option)}>
              {option === '7d' ? '7 days' : option === '30d' ? '30 days' : '90 days'}
            </button>
          ))}
        </div>
      </div>
      {loading && <p role="status">Loading analytics...</p>}
      {error && !loading && <div className="error-message" role="alert">{error} <button className="inline-action" type="button" onClick={() => onRangeChange(range)}>Retry</button></div>}
      {!loading && !error && <><div className="metrics"><SummaryCard label="Clicks" value={(current?.totalClicks ?? 0).toLocaleString()} caption="Eventually consistent" /></div><div className="chart-frame" role="img" aria-label={`${range} UTC clicks by day for ${link.name ?? link.shortCode}`}><div className="chart"><ResponsiveContainer width="100%" height="100%"><LineChart data={points} margin={{ top: 12, right: 12, left: 0, bottom: 8 }}><CartesianGrid strokeDasharray="3 3" stroke="#e4e7ec" /><XAxis dataKey="date" tickFormatter={(value: string) => formatDay(value)} interval="preserveStartEnd" minTickGap={24} tick={{ fontSize: 11, fill: '#667085' }} /><YAxis allowDecimals={false} width={32} tick={{ fontSize: 11, fill: '#667085' }} /><Tooltip labelFormatter={(value) => formatDay(String(value), { year: 'numeric', month: 'short', day: 'numeric' })} formatter={(value) => [`${value ?? 0} clicks`, 'Performance']} /><Line type="monotone" dataKey="clicks" stroke="#5b5bd6" strokeWidth={3} dot={{ r: 3, fill: '#5b5bd6' }} activeDot={{ r: 5 }} /></LineChart></ResponsiveContainer></div><div className="chart-legend"><span>Daily clicks (UTC)</span><strong>{chart.hasClicks && chart.peak ? `Peak: ${formatDay(chart.peak.date)} · ${chart.peak.clicks}` : 'No clicks recorded'}</strong></div></div><p className="chart-summary">{chart.hasClicks && chart.peak ? `Most traffic arrived on ${formatDay(chart.peak.date)} with ${chart.peak.clicks} clicks in this UTC range.` : 'No analytics data is available for this range yet.'}</p><details className="chart-data"><summary>View daily values</summary><ul>{points.map((point) => <li key={point.date}>{formatDay(point.date, { year: 'numeric', month: 'long', day: 'numeric' })}: {point.clicks} clicks</li>)}</ul></details></>}
    </section>
  )
}
