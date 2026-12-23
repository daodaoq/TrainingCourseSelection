import {
  Award,
  CalendarDays,
  CheckCircle2,
  ClipboardCheck,
  Clock3,
  FileText,
  Printer,
} from 'lucide-react'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { api, date, dateTime, message, post } from '../../../shared/api'
import type {
  AssignmentView,
  Certificate,
  LessonView,
  TeachingTrack,
} from '../../../shared/extendedTypes'
import { Badge, CourseIcon, Empty, LoadState, Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { FilePicker } from '../../../shared/FilePicker'
import { attachmentApi, uploadAttachments } from '../../attachment/api'
import { AttachmentList } from '../../attachment/components/AttachmentList'
export function TeachingPage() {
  const r = useRequest(() =>
      api<{
        trackCount: number
        completedLessons: number
        availableCheckIns: number
        pendingAssignments: number
        issuedCertificates: number
        tracks: TeachingTrack[]
      }>('/teaching/overview'),
    ),
    toast = useToast()
  const [params, setParams] = useSearchParams()
  const trackId = Number(params.get('trackId'))
  const [lesson, setLesson] = useState<LessonView>(),
    [assignment, setAssignment] = useState<AssignmentView>(),
    [answer, setAnswer] = useState(''),
    [files, setFiles] = useState<File[]>([]),
    [certificate, setCertificate] = useState<Certificate>(),
    [busy, setBusy] = useState(false)
  const attachmentRequest = useRequest(
    () =>
      assignment
        ? attachmentApi.assignment('/attachments', assignment.assignment.id)
        : Promise.resolve(undefined),
    [assignment?.assignment.id],
  )
  const tracks = r.data?.tracks || [],
    track = tracks.find((t) => t.record.id === trackId) || tracks[0]
  async function checkIn() {
    if (!lesson) return
    setBusy(true)
    try {
      await post('/teaching/lessons/' + lesson.lesson.id + '/check-in')
      toast('课时签到成功，学习进度已同步')
      setLesson(undefined)
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function submit() {
    if (!assignment) return
    setBusy(true)
    try {
      await uploadAttachments(
        '/attachments/assignments/' + assignment.assignment.id + '/submit',
        {
          content: answer,
        },
        files,
      )
      toast('作业已提交，等待教务批改')
      setAssignment(undefined)
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function issue() {
    if (!track) return
    setBusy(true)
    try {
      const c = await post<Certificate>('/teaching/certificates/' + track.record.id + '/issue')
      setCertificate(c)
      toast('结业证书已申领')
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <div className="teaching-page">
      <header className="classroom-header">
        <div>
          <h1>教学中心</h1>
          <Link
            className="text-link"
            to={'/resources' + (track ? '?classId=' + track.record.classId : '')}
          >
            <FileText size={15} /> 课程资源
          </Link>
        </div>
        <div className="classroom-totals">
          <div>
            <CheckCircle2 size={19} />
            <span>
              已完成课时 <strong>{r.data?.completedLessons ?? 0}</strong>
            </span>
          </div>
          <div>
            <ClipboardCheck size={19} />
            <span>
              待提交作业 <strong>{r.data?.pendingAssignments ?? 0}</strong>
            </span>
          </div>
          <div>
            <Award size={19} />
            <span>
              已获证书 <strong>{r.data?.issuedCertificates ?? 0}</strong>
            </span>
          </div>
        </div>
      </header>
      <LoadState {...r} retry={r.refresh}>
        {track ? (
          <div className="classroom-workspace">
            <aside className="classroom-sidebar">
              <div className="classroom-sidebar-title">
                <strong>我的班级</strong>
                <span>{tracks.length} 门</span>
              </div>
              <div className="teaching-track-tabs">
                {tracks.map((t) => (
                  <button
                    key={t.record.id}
                    className={
                      'teaching-track-tab ' + (t.record.id === track.record.id ? 'selected' : '')
                    }
                    onClick={() => setParams({ trackId: String(t.record.id) })}
                  >
                    <CourseIcon icon={t.record.icon} color={t.record.color} />
                    <div>
                      <strong>{t.record.courseTitle}</strong>
                      <small>{t.record.className}</small>
                    </div>
                    <Badge status={t.record.status} />
                  </button>
                ))}
              </div>
            </aside>
            <div className="classroom-main">
              <div className="teaching-overview panel">
                <div>
                  <h2>{track.record.className}</h2>
                  <p>
                    {track.record.instructor} · {track.record.startDate} — {track.record.endDate}
                  </p>
                </div>
                <div className="teaching-progress">
                  <span>课程学习进度</span>
                  <strong>{track.record.progress}%</strong>
                  <div className="progress-track">
                    <div style={{ width: track.record.progress + '%' }} />
                  </div>
                </div>
              </div>
              <div className="teaching-grid">
                <section className="panel">
                  <div className="panel-heading">
                    <div>
                      <h2>
                        <CalendarDays size={18} /> 课时计划
                      </h2>
                      <p>
                        {track.lessons.filter((l) => l.completed).length} / {track.lessons.length}{' '}
                        课时已签到
                      </p>
                    </div>
                  </div>
                  <div className="teaching-list">
                    {track.lessons.length ? (
                      track.lessons.map((l) => (
                        <article className="lesson-row" key={l.lesson.id}>
                          <span className="lesson-number">
                            {String(l.lesson.sortOrder).padStart(2, '0')}
                          </span>
                          <div className="grow">
                            <strong>{l.lesson.title}</strong>
                            <p>{l.lesson.objective}</p>
                            <small>
                              <Clock3 size={13} />
                              {dateTime(l.lesson.startAt)} — {l.lesson.endAt.slice(11, 16)}
                            </small>
                          </div>
                          <div className="lesson-actions">
                            <span
                              className={
                                'badge ' +
                                (l.completed ? 'completed' : l.canCheckIn ? 'open' : 'pending')
                              }
                            >
                              <span className="badge-dot" />
                              {l.completed ? '已签到' : l.canCheckIn ? '可签到' : '未开始'}
                            </span>
                            <button className="button secondary" onClick={() => setLesson(l)}>
                              {l.canCheckIn ? '学习/签到' : '详情'}
                            </button>
                          </div>
                        </article>
                      ))
                    ) : (
                      <Empty title="暂无课时安排" detail="教务老师将在开课前发布教学计划。" />
                    )}
                  </div>
                </section>
                <section className="panel">
                  <div className="panel-heading">
                    <div>
                      <h2>
                        <ClipboardCheck size={18} /> 实践作业
                      </h2>
                      <p>
                        {track.assignments.length} 个任务 ·{' '}
                        {track.assignments.filter((a) => a.submission?.status === 'GRADED').length}{' '}
                        个已批改
                      </p>
                    </div>
                  </div>
                  <div className="teaching-list">
                    {track.assignments.length ? (
                      track.assignments.map((a) => (
                        <article className="assignment-row" key={a.assignment.id}>
                          <span className="doc-icon">
                            <FileText size={20} />
                          </span>
                          <div className="grow">
                            <strong>{a.assignment.title}</strong>
                            <small>
                              截止 {dateTime(a.assignment.deadline)} · 满分 {a.assignment.maxScore}
                            </small>
                            <p>
                              {a.submission?.status === 'GRADED'
                                ? '得分 ' + a.submission.score + ' / ' + a.assignment.maxScore
                                : a.submission
                                  ? '已提交，等待批改'
                                  : '尚未提交'}
                            </p>
                          </div>
                          <button
                            className="button secondary"
                            onClick={() => {
                              setAssignment(a)
                              setAnswer(a.submission?.content || '')
                              setFiles([])
                            }}
                          >
                            {a.canSubmit ? '提交作业' : '查看详情'}
                          </button>
                        </article>
                      ))
                    ) : (
                      <Empty title="暂无实践作业" />
                    )}
                  </div>
                </section>
              </div>
              <section className="panel certificate-panel">
                <div className="certificate-icon">
                  <Award size={33} />
                </div>
                <div className="grow">
                  <h2>职业培训结业证书</h2>
                  <p>{track.certificate.reason}</p>
                </div>
                {track.certificate.certificate ? (
                  <button
                    className="button primary"
                    onClick={() => setCertificate(track.certificate.certificate)}
                  >
                    查看证书
                  </button>
                ) : (
                  <button
                    className="button primary"
                    disabled={!track.certificate.eligible || busy}
                    onClick={issue}
                  >
                    申领证书
                  </button>
                )}
              </section>
            </div>
          </div>
        ) : (
          <div className="panel">
            <Empty title="还没有教学课程" detail="完成报名缴费后，即可查看课时计划与作业。" />
            <div className="center-action">
              <Link className="button primary" to="/courses">
                浏览课程
              </Link>
            </div>
          </div>
        )}
      </LoadState>
      {lesson && (
        <Modal
          title={lesson.lesson.title}
          onClose={() => setLesson(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setLesson(undefined)}>
                关闭
              </button>
              {lesson.canCheckIn && (
                <button className="button primary" disabled={busy} onClick={checkIn}>
                  <CheckCircle2 size={17} /> 确认学习签到
                </button>
              )}
            </>
          }
        >
          <div className="key-values">
            <div>
              <span>教学目标</span>
              <b>{lesson.lesson.objective}</b>
            </div>
            <div>
              <span>授课时间</span>
              <b>{dateTime(lesson.lesson.startAt)}</b>
            </div>
          </div>
          <h3 className="modal-subtitle">课程内容</h3>
          <div className="doc-body">{lesson.lesson.content}</div>
          {lesson.completed && (
            <div className="notice success">已于 {dateTime(lesson.completedAt || '')} 完成签到</div>
          )}
        </Modal>
      )}
      {assignment && (
        <Modal
          title={assignment.assignment.title}
          onClose={() => setAssignment(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setAssignment(undefined)}>
                关闭
              </button>
              {assignment.canSubmit && (
                <button
                  className="button primary"
                  disabled={busy || (!answer.trim() && !files.length)}
                  onClick={submit}
                >
                  提交作业
                </button>
              )}
            </>
          }
        >
          <div className="notice">
            截止 {dateTime(assignment.assignment.deadline)} · 满分 {assignment.assignment.maxScore}
          </div>
          <div className="doc-body">{assignment.assignment.instructions}</div>
          {attachmentRequest.loading ? (
            <p className="muted">正在加载附件…</p>
          ) : attachmentRequest.error ? (
            <p className="notice">{attachmentRequest.error}</p>
          ) : (
            !!attachmentRequest.data?.materials.length && (
              <div className="attachment-section">
                <strong>任务附件</strong>
                <AttachmentList base="/attachments" files={attachmentRequest.data.materials} />
              </div>
            )
          )}
          <label className="field-label">
            作业正文
            <textarea
              rows={8}
              value={answer}
              onChange={(e) => setAnswer(e.target.value)}
              disabled={!assignment.canSubmit}
              maxLength={20000}
            />
          </label>
          {!attachmentRequest.loading &&
            !attachmentRequest.error &&
            !!attachmentRequest.data?.submission.length && (
              <div className="attachment-section">
                <strong>已提交的成果文件</strong>
                <AttachmentList base="/attachments" files={attachmentRequest.data.submission} />
              </div>
            )}
          {assignment.canSubmit && (
            <div className="attachment-section">
              <strong>
                {attachmentRequest.data?.submission.length
                  ? '更换成果附件（选填）'
                  : '成果附件（选填）'}
              </strong>
              <FilePicker files={files} onChange={setFiles} disabled={busy} />
            </div>
          )}
          {assignment.submission?.status === 'GRADED' && (
            <div className="notice success">
              <strong>{assignment.submission.score} 分</strong> · {assignment.submission.feedback}
            </div>
          )}
        </Modal>
      )}
      {certificate && (
        <Modal
          title="职业培训结业证书"
          onClose={() => setCertificate(undefined)}
          footer={
            <button className="button primary" onClick={() => window.print()}>
              <Printer size={17} /> 打印证书
            </button>
          }
        >
          <div className="certificate-print">
            <Award size={52} />
            <div className="certificate-kicker">XUETU TRAINING CERTIFICATE</div>
            <h2>职业培训结业证书</h2>
            <p>兹证明</p>
            <h3>{certificate.studentName}</h3>
            <p>
              已完成「{certificate.courseTitle}」培训课程
              <br />共 {certificate.hours} 学时，并通过学习考核。
            </p>
            <div className="certificate-code">{certificate.code}</div>
            <p>学途无忧 · 颁发日期 {date(certificate.issuedAt)}</p>
          </div>
        </Modal>
      )}
    </div>
  )
}
