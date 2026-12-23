import {
  ArrowRight,
  BookOpen,
  CalendarDays,
  CheckCircle2,
  Target,
  TrendingUp,
  UserRound,
} from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, date, message, put } from '../../../shared/api'
import type { Learning } from '../../../shared/types'
import { Badge, CourseIcon, Empty, LoadState, Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { GrowthIllustration } from '../../../shared/illustrations/GrowthIllustration'

function canUpdate(record: Learning) {
  return record.status === 'ACTIVE' && record.startDate <= new Date().toLocaleDateString('sv-SE')
}

export function LearningPage() {
  const request = useRequest(() => api<Learning[]>('/learning'))
  const toast = useToast()
  const [chosen, setChosen] = useState<Learning>()
  const [progress, setProgress] = useState(0)
  const [busy, setBusy] = useState(false)
  const [filter, setFilter] = useState('ALL')
  const list = request.data || []
  const active = list.filter((r) => r.status === 'ACTIVE')
  const completed = list.filter((r) => r.status === 'COMPLETED')
  const current = active.find(canUpdate) || active[0] || completed[0]
  const visible = list.filter((r) => filter === 'ALL' || r.status === filter)

  function edit(record: Learning) {
    setChosen(record)
    setProgress(record.progress)
  }
  async function save() {
    if (!chosen) return
    setBusy(true)
    try {
      await put<Learning>('/learning/' + chosen.id + '/progress', { progress })
      setChosen(undefined)
      request.refresh()
      toast('学习进度已更新')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="records-page">
      <header className="records-heading">
        <div>
          <h1>学习档案</h1>
          <div className="button-group">
            <Link className="text-link" to="/study-plan">
              <Target size={15} /> AI 学习规划
            </Link>
            <Link className="text-link" to="/warnings">
              学习预警 <ArrowRight size={15} />
            </Link>
          </div>
        </div>
        <GrowthIllustration className="record-heading-art" />
      </header>
      <LoadState {...request} retry={request.refresh}>
        <div className="records-overview">
          <section className="record-spotlight">
            <div className="record-spotlight-copy">
              <span className="record-spotlight-kicker">
                <BookOpen size={17} /> {current?.status === 'ACTIVE' ? '继续学习' : '学习档案'}
              </span>
              {current ? (
                <>
                  <h2>{current.courseTitle}</h2>
                  <p>
                    {current.className} · {current.instructor}
                  </p>
                  <div className="record-spotlight-actions">
                    <Link className="button primary" to={'/teaching?trackId=' + current.id}>
                      进入教学中心 <ArrowRight size={17} />
                    </Link>
                    {canUpdate(current) && (
                      <button className="button secondary" onClick={() => edit(current)}>
                        记录进度
                      </button>
                    )}
                  </div>
                </>
              ) : (
                <>
                  <h2>暂无学习档案</h2>

                  <Link className="button primary" to="/courses">
                    浏览课程 <ArrowRight size={17} />
                  </Link>
                </>
              )}
            </div>
            {current ? (
              <div
                className="record-spotlight-ring"
                role="progressbar"
                aria-label="当前学习进度"
                aria-valuenow={current.progress}
                aria-valuemin={0}
                aria-valuemax={100}
                style={{
                  background: 'conic-gradient(var(--primary) ' + current.progress + '%, #e0e0e0 0)',
                }}
              >
                <div>
                  <strong>{current.progress}%</strong>
                  <small>课程进度</small>
                </div>
              </div>
            ) : (
              <span className="record-empty-icon">
                <TrendingUp size={86} strokeWidth={1} />
              </span>
            )}
          </section>
          <aside className="record-summary">
            <h3>成长记录</h3>
            <div>
              <span>
                <BookOpen size={18} /> 培训档案
              </span>
              <strong>{list.length}</strong>
            </div>
            <div>
              <span>
                <Target size={18} /> 学习中
              </span>
              <strong>{active.length}</strong>
            </div>
            <div>
              <span>
                <CheckCircle2 size={18} /> 已完成
              </span>
              <strong>{completed.length}</strong>
            </div>
            <Link className="text-link" to="/teaching">
              查看课时和证书 <ArrowRight size={15} />
            </Link>
          </aside>
        </div>
        <div className="record-list-heading">
          <div>
            <h2>学习记录</h2>
          </div>
          <div className="record-filters">
            {[
              ['ALL', '全部'],
              ['ACTIVE', '学习中'],
              ['COMPLETED', '已完成'],
              ['CLOSED', '已关闭'],
            ].map(([key, label]) => (
              <button
                className={filter === key ? 'selected' : ''}
                key={key}
                onClick={() => setFilter(key)}
              >
                {label}
              </button>
            ))}
          </div>
        </div>
        {visible.length ? (
          <div className="record-timeline">
            {visible.map((l) => (
              <article className="record-entry" key={l.id}>
                <div className="record-marker">
                  <CourseIcon icon={l.icon} color={l.color} />
                </div>
                <div className="record-entry-content">
                  <div className="record-entry-heading">
                    <div>
                      <Link to={'/courses/' + l.courseId}>
                        <h3>{l.courseTitle}</h3>
                      </Link>
                      <p>{l.className}</p>
                    </div>
                    <Badge status={l.status} />
                  </div>
                  <div className="record-entry-meta">
                    <span>
                      <CalendarDays size={15} />
                      {l.startDate} — {l.endDate}
                    </span>
                    <span>
                      <UserRound size={15} />
                      {l.instructor}
                    </span>
                  </div>
                  <div className="record-entry-progress">
                    <div className="progress-track">
                      <div style={{ width: l.progress + '%' }} />
                    </div>
                    <strong>{l.progress}%</strong>
                  </div>
                  <div className="record-entry-bottom">
                    <small>更新于 {date(l.updatedAt)}</small>
                    <div>
                      {l.progress >= 50 && l.status !== 'CLOSED' && (
                        <Link
                          className="text-link"
                          to={'/courses/' + l.courseId + '#course-reviews'}
                        >
                          课程评价
                        </Link>
                      )}
                      <button
                        className="button secondary"
                        disabled={!canUpdate(l)}
                        onClick={() => edit(l)}
                      >
                        更新进度
                      </button>
                    </div>
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="panel">
            <Empty title="暂无相关学习记录" />
          </div>
        )}
      </LoadState>
      {chosen && (
        <Modal
          title="更新学习进度"
          help="学习进度达到 100% 后自动标记为已完成。"
          onClose={() => setChosen(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setChosen(undefined)}>
                取消
              </button>
              <button className="button primary" disabled={busy} onClick={save}>
                {busy ? '保存中…' : '保存进度'}
              </button>
            </>
          }
        >
          <div className="modal-course">
            <CourseIcon icon={chosen.icon} color={chosen.color} />
            <div>
              <strong>{chosen.courseTitle}</strong>
              <p>当前进度 {chosen.progress}%</p>
            </div>
          </div>
          <label className="range-label">
            已完成学习进度 <b>{progress}%</b>
          </label>
          <input
            className="range"
            type="range"
            min={chosen.progress}
            max={100}
            value={progress}
            onChange={(e) => setProgress(Number(e.target.value))}
          />
        </Modal>
      )}
    </div>
  )
}
