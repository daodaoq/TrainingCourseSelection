import { useState, type FormEvent } from 'react'
import { MessageSquareText } from 'lucide-react'
import { LoadState, Empty, Modal, useToast } from '../../../shared/ui'
import { Pagination } from '../../../shared/Pagination'
import { message } from '../../../shared/api'
import { useRequest } from '../../../shared/useRequest'
import { evaluationApi } from '../api'
import { RatingDisplay } from './RatingDisplay'
import { ReviewCard } from './ReviewCard'
import type { PublicReview } from '../types'

export function TeacherReviews({ classId }: { classId: number }) {
  const [page, setPage] = useState(1)
  const request = useRequest(() => evaluationApi.classOverview(classId, page), [classId, page])
  const [selected, setSelected] = useState<PublicReview>()
  const [content, setContent] = useState('')
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  async function reply(e: FormEvent) {
    e.preventDefault()
    if (!selected) return
    setBusy(true)
    try {
      await evaluationApi.reply(classId, selected.id, content)
      setSelected(undefined)
      request.refresh()
      toast('回复已公开')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <section className="panel course-review-section">
        <div className="panel-heading">
          <div>
            <h2>班级学习反馈</h2>
            <p>查看本班已公开评价与评分统计，并回复学员建议。</p>
          </div>
        </div>
        <LoadState {...request} retry={request.refresh}>
          {request.data && (
            <>
              <RatingDisplay summary={request.data.summary} />
              <div className="review-card-list">
                {request.data.reviews.items.length ? (
                  request.data.reviews.items.map((r) => (
                    <ReviewCard
                      key={r.id}
                      review={r}
                      action={
                        <button
                          className="button secondary"
                          onClick={() => {
                            setSelected(r)
                            setContent(r.instructorReply || '')
                          }}
                        >
                          <MessageSquareText size={16} />{' '}
                          {r.instructorReply ? '修改回复' : '回复评价'}
                        </button>
                      }
                    />
                  ))
                ) : (
                  <Empty title="暂无本班公开评价" />
                )}
              </div>
              <Pagination {...request.data.reviews} onChange={setPage} />
            </>
          )}
        </LoadState>
      </section>
      {selected && (
        <Modal
          title="回复课程评价"
          onClose={() => setSelected(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setSelected(undefined)}>
                取消
              </button>
              <button
                form="teacher-review-reply"
                type="submit"
                className="button primary"
                disabled={busy}
              >
                发布回复
              </button>
            </>
          }
        >
          <p className="review-comment">{selected.comment}</p>
          <form id="teacher-review-reply" className="admin-form" onSubmit={reply}>
            <label>
              讲师回复
              <textarea
                rows={5}
                required
                maxLength={1000}
                value={content}
                onChange={(e) => setContent(e.target.value)}
              />
            </label>
          </form>
        </Modal>
      )}
    </>
  )
}
