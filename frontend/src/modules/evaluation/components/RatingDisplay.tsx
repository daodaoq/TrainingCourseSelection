import { Star } from 'lucide-react'
import type { RatingSummary } from '../types'

export function Stars({ value }: { value: number }) {
  return (
    <span className="review-stars" aria-label={value + ' 星'}>
      {[1, 2, 3, 4, 5].map((n) => (
        <Star
          key={n}
          size={16}
          fill={n <= Math.round(value) ? 'currentColor' : 'none'}
          className={n <= Math.round(value) ? 'filled' : 'unfilled'}
        />
      ))}
    </span>
  )
}
export function RatingDisplay({ summary }: { summary: RatingSummary }) {
  return (
    <section className="review-summary">
      <div className="review-overall">
        <span className="muted">综合评分</span>
        <strong>
          {summary.count ? Number(summary.overall).toFixed(1) : '—'}
          <small> / 5</small>
        </strong>
        <Stars value={summary.overall} />
        <p>{summary.count ? summary.count + ' 条已公开评价' : '暂无公开评价'}</p>
      </div>
      <div className="review-histogram">
        {[5, 4, 3, 2, 1].map((star) => {
          const count = summary.distribution[star] || 0
          return (
            <div className="review-histogram-row" key={star}>
              <span>{star} 星</span>
              <progress value={count} max={summary.count || 1} />
              <span>{count}</span>
            </div>
          )
        })}
      </div>
      <div className="review-dimensions">
        {[
          ['课程内容', summary.content],
          ['授课质量', summary.instructor],
          ['教务服务', summary.service],
        ].map(([label, score]) => (
          <div key={label}>
            <span>{label}</span>
            <strong>{summary.count ? Number(score).toFixed(1) : '—'}</strong>
          </div>
        ))}
      </div>
    </section>
  )
}
