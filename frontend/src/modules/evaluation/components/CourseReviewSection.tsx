import { MessageCircle, Pencil, Plus } from 'lucide-react'
import { useEffect, useState } from 'react'
import { HeadingWithHelp } from '../../../shared/HelpTip'
import { Empty, LoadState } from '../../../shared/ui'
import { Pagination } from '../../../shared/Pagination'
import { useRequest } from '../../../shared/useRequest'
import { evaluationApi } from '../api'
import { RatingDisplay, Stars } from './RatingDisplay'
import { ReviewCard, ReviewStatusBadge } from './ReviewCard'
import { ReviewEditor } from './ReviewEditor'

export function CourseReviewSection({ courseId }: { courseId: number }) {
  const [page, setPage] = useState(1)
  const [editing, setEditing] = useState(false)
  const request = useRequest(() => evaluationApi.course(courseId, page), [courseId, page])
  const data = request.data
  const own = data?.eligibility.existing
  useEffect(() => {
    if (data && window.location.hash === '#course-reviews') {
      document.getElementById('course-reviews')?.scrollIntoView({ behavior: 'smooth' })
    }
  }, [!!data])
  return (
    <section className="panel course-review-section" id="course-reviews">
      <div className="panel-heading">
        <div>
          <HeadingWithHelp label="评价规则" help="评价由实际参加培训的学员提交，审核通过后公开。">
            <MessageCircle size={20} /> 学员评价
          </HeadingWithHelp>
        </div>
        {data?.eligibility.eligible && (
          <button className="button primary" onClick={() => setEditing(true)}>
            {own ? <Pencil size={17} /> : <Plus size={17} />} {own ? '修改评价' : '撰写评价'}
          </button>
        )}
      </div>
      <LoadState {...request} retry={request.refresh}>
        {data && (
          <>
            <RatingDisplay summary={data.summary} />
            {own ? (
              <div className="review-own-preview">
                <div>
                  <strong>我的评价</strong>
                  <ReviewStatusBadge status={own.status} />
                  <Stars value={own.overall} />
                </div>
                <p>{own.comment}</p>
                {own.moderationNote && (
                  <p className="review-moderation-note">教务反馈：{own.moderationNote}</p>
                )}
              </div>
            ) : (
              !data.eligibility.eligible && (
                <p className="review-eligibility">{data.eligibility.reason}</p>
              )
            )}
            <div className="review-card-list">
              {data.reviews.items.length ? (
                data.reviews.items.map((r) => <ReviewCard review={r} key={r.id} />)
              ) : (
                <Empty title="暂无已公开评价" />
              )}
            </div>
            <Pagination
              page={data.reviews.page}
              totalPages={data.reviews.totalPages}
              total={data.reviews.total}
              onChange={setPage}
            />
          </>
        )}
      </LoadState>
      {editing && data && (
        <ReviewEditor
          courseId={courseId}
          eligibility={data.eligibility}
          onClose={() => setEditing(false)}
          onSaved={() => {
            setEditing(false)
            setPage(1)
            request.refresh()
          }}
        />
      )}
    </section>
  )
}
