import { Search } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { dateTime, message } from '../../../shared/api'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { Pagination } from '../../../shared/Pagination'
import { useRequest } from '../../../shared/useRequest'
import { evaluationApi } from '../api'
import { ReviewStatusBadge } from '../components/ReviewCard'
import { Stars } from '../components/RatingDisplay'
import type { AdminReview } from '../types'

const decisions = {
  APPROVE: '通过审核',
  REJECT: '驳回评价',
  HIDE: '隐藏评价',
  RESTORE: '恢复公开',
} as const
type Decision = keyof typeof decisions
export function AdminEvaluationPage() {
  const [status, setStatus] = useState('PENDING')
  const [keyword, setKeyword] = useState('')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(1)
  const request = useRequest(
    () => evaluationApi.adminList({ status, keyword: search, page }),
    [status, search, page],
  )
  const [selected, setSelected] = useState<AdminReview>()
  const [decision, setDecision] = useState<Decision>()
  const [note, setNote] = useState('')
  const [busy, setBusy] = useState(false)
  const toast = useToast()

  function searchReviews(e: FormEvent) {
    e.preventDefault()
    setPage(1)
    setSearch(keyword)
  }
  function inspect(row: AdminReview) {
    setSelected(row)
    setDecision(undefined)
    setNote('')
  }
  async function moderate(e: FormEvent) {
    e.preventDefault()
    if (!selected || !decision) return
    setBusy(true)
    try {
      await evaluationApi.moderate(selected.review.id, decision, note)
      toast('评价审核状态已更新')
      setSelected(undefined)
      request.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  const review = selected?.review
  return (
    <>
      <PageHeader
        title="课程评价审核"
        description="维护真实培训反馈，审核学员评价并管理公开状态。"
      />
      <div className="filter-panel inline-filter">
        <select
          aria-label="评价状态"
          value={status}
          onChange={(e) => {
            setStatus(e.target.value)
            setPage(1)
          }}
        >
          <option value="PENDING">待审核</option>
          <option value="">全部状态</option>
          <option value="PUBLISHED">已公开</option>
          <option value="REJECTED">已驳回</option>
          <option value="HIDDEN">已隐藏</option>
        </select>
        <form className="review-search-form" onSubmit={searchReviews}>
          <div className="search-input">
            <Search size={18} />
            <input
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="搜索评价内容"
            />
          </div>
          <button className="button secondary">搜索</button>
        </form>
        <span className="muted">共 {request.data?.total || 0} 条</span>
      </div>
      <LoadState {...request} retry={request.refresh}>
        <AdminTable
          headers={['课程 / 班级', '学员', '总体评分', '评价内容', '状态', '提交时间', '操作']}
          count={request.data?.items.length || 0}
        >
          {request.data?.items.map((row) => (
            <tr key={row.review.id}>
              <td>
                <strong>{row.review.courseTitle}</strong>
                <small>{row.review.className}</small>
              </td>
              <td>
                {row.studentName}
                <small>{row.review.anonymous ? '匿名展示' : '实名展示'}</small>
              </td>
              <td>
                <Stars value={row.review.overall} />
                <small>{row.review.overall} / 5</small>
              </td>
              <td className="review-admin-comment">{row.review.comment}</td>
              <td>
                <ReviewStatusBadge status={row.review.status} />
              </td>
              <td>{dateTime(row.review.updatedAt)}</td>
              <td>
                <button className="button secondary" onClick={() => inspect(row)}>
                  {row.review.status === 'PENDING' ? '审核' : '查看详情'}
                </button>
              </td>
            </tr>
          ))}
        </AdminTable>
        {request.data && <Pagination {...request.data} onChange={setPage} />}
      </LoadState>
      {selected && review && (
        <Modal
          title="课程评价详情"
          onClose={() => setSelected(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setSelected(undefined)}>
                关闭
              </button>
              {decision && (
                <button
                  className="button primary"
                  type="submit"
                  form="review-moderate-form"
                  disabled={busy}
                >
                  确认{decisions[decision]}
                </button>
              )}
            </>
          }
        >
          <div className="review-moderation-info">
            <div className="review-card-top">
              <strong>{review.courseTitle}</strong>
              <ReviewStatusBadge status={review.status} />
            </div>
            <p className="muted">
              {selected.studentName} · {review.className} · {review.anonymous ? '匿名' : '实名'}
            </p>
            <Stars value={review.overall} />
            <div className="review-detail-ratings">
              <span>内容 {review.contentRating} 星</span>
              <span>授课 {review.instructorRating} 星</span>
              <span>服务 {review.serviceRating} 星</span>
            </div>
            <p className="review-comment">{review.comment}</p>
            {review.moderationNote && (
              <p className="review-moderation-note">上次审核反馈：{review.moderationNote}</p>
            )}
            {review.instructorReply && (
              <div className="review-response">
                <strong>讲师回复</strong>
                <p>{review.instructorReply}</p>
              </div>
            )}
          </div>
          <form className="admin-form" id="review-moderate-form" onSubmit={moderate}>
            <div className="review-decision-buttons">
              {(
                (review.status === 'PENDING'
                  ? ['APPROVE', 'REJECT']
                  : review.status === 'PUBLISHED'
                    ? ['HIDE']
                    : review.status === 'HIDDEN'
                      ? ['RESTORE']
                      : []) as Decision[]
              ).map((d) => (
                <button
                  type="button"
                  key={d}
                  className={'button ' + (decision === d ? 'primary' : 'secondary')}
                  onClick={() => setDecision(d)}
                >
                  {decisions[d]}
                </button>
              ))}
            </div>
            {decision && (
              <label>
                审核说明{decision === 'REJECT' || decision === 'HIDE' ? '（必填）' : '（选填）'}
                <textarea
                  rows={4}
                  required={decision === 'REJECT' || decision === 'HIDE'}
                  maxLength={500}
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                  placeholder="说明审核结果，学员会收到反馈通知"
                />
              </label>
            )}
          </form>
        </Modal>
      )}
    </>
  )
}
