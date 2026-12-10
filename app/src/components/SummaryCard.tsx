type Props = { label: string; value: string; caption?: string; positive?: boolean }

export function SummaryCard({ label, value, caption, positive }: Props) {
  return (
    <article className="summary-card">
      <span>{label}</span>
      <strong className={positive ? 'positive' : ''}>{value}</strong>
      {caption && <small>{caption}</small>}
    </article>
  )
}
