import { MessageSquareText } from 'lucide-react'
import type { ReactNode } from 'react'
import { date } from '../../../shared/api'
import { Stars } from './RatingDisplay'
import type { PublicReview, ReviewStatus } from '../types'
import { reviewStatusLabels } from '../types'

export function ReviewStatusBadge({ status }: { status: ReviewStatus }) {
  const color = { PENDING: 'pending', PUBLISHED: 'paid', REJECTED: 'refunded', HIDDEN: 'ended' }[
    status
  ]
  return (
    <span className={'badge ' + color}>
      <span className="badge-dot" />
      {reviewStatusLabels[status]}
    </span>
  )
}
export function ReviewCard({ review, action }: { review: PublicReview; action?: ReactNode }) {
  return (
    <article className="review-card">
      <div className="review-card-top">
        <div className="table-course">
          <span className="avatar">{review.author[0]}</span>
          <div>
            <strong>{review.author}</strong>
            <small>{date(review.updatedAt)}</small>
          </div>
        </div>
        <Stars value={review.overall} />
      </div>
      <div className="review-detail-ratings">
        <span>内容 {review.contentRating} 星</span>
        <span>授课 {review.instructorRating} 星</span>
        <span>服务 {review.serviceRating} 星</span>
      </div>
      <p className="review-comment">{review.comment}</p>
      {review.instructorReply && (
        <div className="review-response">
          <strong>
            <MessageSquareText size={16} /> {review.replyInstructorName || '讲师'} 回复
          </strong>
          <p>{review.instructorReply}</p>
          {review.repliedAt && <small className="muted">{date(review.repliedAt)}</small>}
        </div>
      )}
      {action && <div className="review-card-actions">{action}</div>}
    </article>
  )
}
