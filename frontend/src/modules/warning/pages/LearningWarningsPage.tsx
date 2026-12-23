import { AlertTriangle, CheckCircle2, Clock3, RefreshCw } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, dateTime, message, post, query } from '../../../shared/api'
import { AdminTable } from '../../../shared/AdminTable'
import { IconTile } from '../../../shared/IconTile'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import { Empty, LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { useAuth } from '../../auth/context/AuthContext'

type Warning = {
  id: number
  studentName: string
  courseTitle: string
  className: string
  warningType: string
  severity: 'HIGH' | 'MEDIUM'
  detail: string
  status: 'OPEN' | 'FOLLOWED_UP' | 'RESOLVED'
  firstSeenAt: string
  lastSeenAt: string
  resolvedAt?: string
  followUp?: string
  handledAt?: string
}
const labels: Record<string, string> = {
  PROGRESS: '进度落后',
  INACTIVE: '学习停滞',
  ASSIGNMENT: '作业逾期',
  EXAM: '必考未通过',
}
const states = { OPEN: '待跟进', FOLLOWED_UP: '已跟进', RESOLVED: '已解除' }
function State({ status }: { status: Warning['status'] }) {
  return (
    <span
      className={
        'badge ' +
        (status === 'RESOLVED' ? 'completed' : status === 'FOLLOWED_UP' ? 'open' : 'pending')
      }
    >
      <span className="badge-dot" />
      {states[status]}
    </span>
  )
}
function Severity({ severity }: { severity: Warning['severity'] }) {
  return (
    <span className={'risk-label ' + (severity === 'HIGH' ? 'high' : 'medium')}>
      {severity === 'HIGH' ? '高风险' : '关注'}
    </span>
  )
}
export function LearningWarningsPage() {
  const { user } = useAuth()
  const student = user?.role === 'STUDENT'
  const admin = user?.role === 'ADMIN'
  const base = (admin ? '/admin' : student ? '' : '/teacher') + '/warnings'
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(1)
  const [selected, setSelected] = useState<Warning>()
  const [note, setNote] = useState('')
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  const request = useRequest(
    () => api<PageResult<Warning>>(base + query({ status, page, size: 20 })),
    [base, status, page],
  )
  const rows = request.data?.items || []
  async function scan() {
    setBusy(true)
    try {
      const result = await post<{ detected: number; opened: number; resolved: number }>(
        base + '/scan',
      )
      toast('扫描完成：新增 ' + result.opened + ' 条，解除 ' + result.resolved + ' 条')
      request.refresh()
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function follow() {
    if (!selected) return
    setBusy(true)
    try {
      await post(base + '/' + selected.id + '/follow-up', { note })
      toast('跟进意见已保存并通知学员')
      setSelected(undefined)
      request.refresh()
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <div className="warning-page">
      <PageHeader
        title="学习预警"
        description="系统每十分钟扫描进度、学习停滞、逾期作业和已截止的必考；风险消失后自动解除，教师及教务可跟进。"
        action={
          admin ? (
            <button className="button primary" onClick={scan} disabled={busy}>
              <RefreshCw size={16} />
              {busy ? '扫描中…' : '立即扫描'}
            </button>
          ) : undefined
        }
      />
      <div className="filter-panel inline-filter">
        <div className="pills">
          {[['', '全部'], ...Object.entries(states)].map(([key, label]) => (
            <button
              className={'pill ' + (status === key ? 'selected' : '')}
              key={key}
              onClick={() => {
                setStatus(key)
                setPage(1)
              }}
            >
              {label}
            </button>
          ))}
        </div>
        <span className="muted">{request.data?.total || 0} 条记录</span>
      </div>
      <LoadState {...request} retry={request.refresh}>
        {student ? (
          <div className="warning-cards">
            {rows.map((row) => (
              <article className="panel warning-card" key={row.id}>
                <div className="change-card-heading">
                  <IconTile
                    size="medium"
                    tone={
                      row.status === 'RESOLVED'
                        ? 'green'
                        : row.severity === 'HIGH'
                          ? 'amber'
                          : 'blue'
                    }
                  >
                    {row.status === 'RESOLVED' ? (
                      <CheckCircle2 size={20} />
                    ) : (
                      <AlertTriangle size={20} />
                    )}
                  </IconTile>
                  <div className="grow">
                    <h3>
                      {labels[row.warningType]} · {row.courseTitle}
                    </h3>
                    <small>{row.className}</small>
                  </div>
                  <State status={row.status} />
                </div>
                <div className="warning-detail">
                  <Severity severity={row.severity} />
                  <p>{row.detail}</p>
                </div>
                {row.followUp && (
                  <div className="notice">
                    <strong>老师建议：</strong>
                    {row.followUp}
                  </div>
                )}
                <div className="change-card-footer">
                  <small>
                    <Clock3 size={13} /> {dateTime(row.firstSeenAt)}
                  </small>
                  {row.status !== 'RESOLVED' && (
                    <Link
                      className="button secondary"
                      to={row.warningType === 'EXAM' ? '/assessment' : '/teaching'}
                    >
                      前往学习
                    </Link>
                  )}
                </div>
              </article>
            ))}
            {!rows.length && (
              <section className="panel">
                <Empty title="暂无学习预警" />
              </section>
            )}
          </div>
        ) : (
          <AdminTable
            headers={['学员', '课程 / 班级', '预警类型', '风险原因', '状态', '操作']}
            count={rows.length}
          >
            {rows.map((row) => (
              <tr key={row.id}>
                <td>{row.studentName}</td>
                <td>
                  <strong>{row.courseTitle}</strong>
                  <small>{row.className}</small>
                </td>
                <td>
                  {labels[row.warningType]}
                  <small>
                    <Severity severity={row.severity} />
                  </small>
                </td>
                <td>
                  {row.detail}
                  <small>{dateTime(row.lastSeenAt)}</small>
                </td>
                <td>
                  <State status={row.status} />
                </td>
                <td>
                  <button
                    className="button secondary"
                    onClick={() => {
                      setSelected(row)
                      setNote(row.followUp || '')
                    }}
                  >
                    {row.status === 'RESOLVED' ? '详情' : '跟进'}
                  </button>
                </td>
              </tr>
            ))}
          </AdminTable>
        )}
        {request.data && <Pagination {...request.data} onChange={setPage} />}
      </LoadState>
      {selected && (
        <Modal
          title="学习预警跟进"
          onClose={() => {
            if (!busy) setSelected(undefined)
          }}
          footer={
            <>
              <button className="button secondary" onClick={() => setSelected(undefined)}>
                关闭
              </button>
              {selected.status !== 'RESOLVED' && (
                <button className="button primary" disabled={busy || !note.trim()} onClick={follow}>
                  保存并通知
                </button>
              )}
            </>
          }
        >
          <div className="key-values">
            <div>
              <span>学员</span>
              <b>{selected.studentName}</b>
            </div>
            <div>
              <span>课程班级</span>
              <b>{selected.className}</b>
            </div>
          </div>
          <div className="notice">{selected.detail}</div>
          <label className="field-label">
            跟进记录
            <textarea
              rows={5}
              maxLength={500}
              disabled={selected.status === 'RESOLVED'}
              value={note}
              onChange={(e) => setNote(e.target.value)}
            />
          </label>
        </Modal>
      )}
    </div>
  )
}
