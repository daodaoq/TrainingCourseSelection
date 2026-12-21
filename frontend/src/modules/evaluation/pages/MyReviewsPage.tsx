import { ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'
import { dateTime } from '../../../shared/api'
import { Empty, LoadState } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { evaluationApi } from '../api'
import { ReviewStatusBadge } from '../components/ReviewCard'
import { Stars } from '../components/RatingDisplay'
import { FeedbackIllustration } from '../../../shared/illustrations/FeedbackIllustration'

export function MyReviewsPage() {
  const request = useRequest(evaluationApi.mine)
  return (
    <div className="review-journal">
      <header className="review-journal-heading">
        <div>
          <span className="workspace-kicker">MY FEEDBACK</span>
          <h1>我的课程评价</h1>
          <p>记录学习感受，查看审核反馈和讲师回复。</p>
        </div>
        <FeedbackIllustration className="review-journal-art" />
      </header>
      <div className="review-journal-layout">
        <aside className="review-journal-summary">
          <div>
            <span>已提交评价</span>
            <strong>{request.data?.length || 0}</strong>
          </div>
          <div>
            <span>已公开</span>
            <strong>{request.data?.filter((x) => x.status === 'PUBLISHED').length || 0}</strong>
          </div>
          <div>
            <span>待审核</span>
            <strong>{request.data?.filter((x) => x.status === 'PENDING').length || 0}</strong>
          </div>
          <Link to="/learning" className="text-link">
            查看学习档案 <ArrowRight size={15} />
          </Link>
        </aside>
        <section className="review-journal-main">
          <LoadState {...request} retry={request.refresh}>
            {request.data?.length ? (
              <div className="review-own-grid">
                {request.data.map((r) => (
                  <section className="panel review-own-card" key={r.id}>
                    <div className="review-card-top">
                      <div>
                        <h3>{r.courseTitle}</h3>
                        <p className="muted">{r.className}</p>
                      </div>
                      <ReviewStatusBadge status={r.status} />
                    </div>
                    <Stars value={r.overall} />
                    <p className="review-comment">{r.comment}</p>
                    {r.moderationNote && (
                      <p className="review-moderation-note">教务反馈：{r.moderationNote}</p>
                    )}
                    {r.instructorReply && (
                      <div className="review-response">
                        <strong>讲师回复</strong>
                        <p>{r.instructorReply}</p>
                      </div>
                    )}
                    <div className="review-card-top">
                      <small className="muted">
                        {dateTime(r.updatedAt)} · {r.anonymous ? '匿名' : '实名'}
                      </small>
                      <Link className="text-link" to={'/courses/' + r.courseId + '#course-reviews'}>
                        查看课程 <ArrowRight size={15} />
                      </Link>
                    </div>
                  </section>
                ))}
              </div>
            ) : (
              <section className="panel">
                <Empty
                  title="还没有提交课程评价"
                  detail="学习进度达到 50% 后，可以在课程详情填写评价。"
                />
                <div className="review-empty-action">
                  <Link className="button primary" to="/learning">
                    前往学习档案
                  </Link>
                </div>
              </section>
            )}
          </LoadState>
        </section>
      </div>
    </div>
  )
}
