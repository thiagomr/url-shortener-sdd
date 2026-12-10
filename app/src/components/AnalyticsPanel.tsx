import { useMemo } from 'react'
import { getSeries } from '../data'
import type { DateRange, SessionUrl } from '../types'
import { SummaryCard } from './SummaryCard'

type Props = { link: SessionUrl; range: DateRange; onRangeChange: (range: DateRange) => void }

export function AnalyticsPanel({ link, range, onRangeChange }: Props) {
  const current = getSeries(link, range)
  const chart = useMemo(() => {
    const max = Math.max(...current.points.map((point) => point.clicks), 1)
    const points = current.points.map((point, index) => `${(index / Math.max(current.points.length - 1, 1)) * 100},${100 - (point.clicks / max) * 80}`).join(' ')
    const peak = current.points.reduce((best, point) => point.clicks > best.clicks ? point : best, current.points[0])
    return { points, peak }
  }, [current])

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
      <div className="metrics">
        <SummaryCard label="Clicks" value={link.clicks.toLocaleString()} />
        <SummaryCard label="Returning visitors" value={`${current.returningRate}%`} />
        <SummaryCard label="Change" value={`${current.changePercent >= 0 ? '+' : ''}${current.changePercent}%`} caption="vs previous period" positive={current.changePercent >= 0} />
      </div>
      <div className="chart" role="img" aria-label={`${range} preview clicks for ${link.name ?? link.shortCode}`}>
        <svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true"><polyline points={chart.points} fill="none" vectorEffect="non-scaling-stroke" /></svg>
        <div className="chart-labels">{current.points.map((point) => <span key={point.date}>{point.date}<strong>{point.clicks}</strong></span>)}</div>
      </div>
      <p className="chart-summary">Preview data: Most traffic arrived on {chart.peak.date} with {chart.peak.clicks} clicks in this range.</p>
      <details className="sr-only"><summary>Chart data for {range}</summary><ul>{current.points.map((point) => <li key={point.date}>{point.date}: {point.clicks} clicks</li>)}</ul></details>
    </section>
  )
}
