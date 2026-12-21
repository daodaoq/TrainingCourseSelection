import { Star } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Modal, useToast } from '../../../shared/ui'
import { message } from '../../../shared/api'
import { evaluationApi } from '../api'
import type { ReviewEligibility, ReviewFormData } from '../types'

type RatingKey = 'overall' | 'contentRating' | 'instructorRating' | 'serviceRating'
const ratingFields: [RatingKey, string][] = [
  ['overall', '整体感受'],
  ['contentRating', '课程内容'],
  ['instructorRating', '授课质量'],
  ['serviceRating', '教务服务'],
]

export function ReviewEditor({
  courseId,
  eligibility,
  onClose,
  onSaved,
}: {
  courseId: number
  eligibility: ReviewEligibility
  onClose: () => void
  onSaved: () => void
}) {
  const initial = eligibility.existing
  const [form, setForm] = useState<ReviewFormData>({
    recordId: eligibility.recordId!,
    overall: initial?.overall || 0,
    contentRating: initial?.contentRating || 0,
    instructorRating: initial?.instructorRating || 0,
    serviceRating: initial?.serviceRating || 0,
    comment: initial?.comment || '',
    anonymous: initial?.anonymous ?? true,
  })
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  async function submit(e: FormEvent) {
    e.preventDefault()
    if (ratingFields.some(([key]) => form[key] < 1)) {
      toast('请完成全部四项评分', 'error')
      return
    }
    setBusy(true)
    try {
      await evaluationApi.submit(courseId, form)
      toast('评价已提交，等待教务审核')
      onSaved()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <Modal
      title={initial ? '修改课程评价' : '提交课程评价'}
      onClose={onClose}
      footer={
        <>
          <button className="button secondary" onClick={onClose}>
            取消
          </button>
          <button
            className="button primary"
            form="course-review-form"
            type="submit"
            disabled={busy}
          >
            提交审核
          </button>
        </>
      }
    >
      <form id="course-review-form" className="admin-form" onSubmit={submit}>
        <p className="muted">
          请根据你的真实学习体验评分。评价审核通过后公开，重新编辑时将再次审核。
        </p>
        <div className="review-editor-ratings">
          {ratingFields.map(([key, label]) => (
            <div className="review-rating-field" key={key}>
              <span>{label}</span>
              <div role="group" aria-label={label} className="review-rating-buttons">
                {[1, 2, 3, 4, 5].map((n) => (
                  <button
                    type="button"
                    key={n}
                    aria-label={label + ' ' + n + ' 星'}
                    aria-pressed={form[key] === n}
                    onClick={() => setForm({ ...form, [key]: n })}
                    className={n <= form[key] ? 'selected' : ''}
                  >
                    <Star size={25} fill={n <= form[key] ? 'currentColor' : 'none'} />
                  </button>
                ))}
              </div>
            </div>
          ))}
        </div>
        <label>
          学习体验
          <textarea
            rows={5}
            required
            minLength={5}
            maxLength={1500}
            placeholder="课程内容、讲师授课或教务服务有哪些帮助？还有哪些建议？"
            value={form.comment}
            onChange={(e) => setForm({ ...form, comment: e.target.value })}
          />
        </label>
        <label className="review-anonymous">
          <input
            type="checkbox"
            checked={form.anonymous}
            onChange={(e) => setForm({ ...form, anonymous: e.target.checked })}
          />{' '}
          匿名公开评价
        </label>
        <p className="muted">开启匿名后，其他学员及讲师看不到你的身份，教务仍可进行审核。</p>
      </form>
    </Modal>
  )
}
