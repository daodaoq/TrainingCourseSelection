import { BookOpen, ClipboardCheck, Paperclip, Pencil, Plus, Users } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { dateTime, message, post, put } from '../../../shared/api'
import type { AdminPlan, Assignment, Lesson, Submission } from '../../../shared/extendedTypes'
import type { TrainingClass } from '../../../shared/types'
import { Badge, LoadState, Modal, useToast } from '../../../shared/ui'
import { AdminTable as Table } from '../../../shared/AdminTable'
import { MaterialEditor } from '../../attachment/components/MaterialEditor'
import { SubmissionAttachments } from '../../attachment/components/SubmissionAttachments'
type LessonForm = Omit<Lesson, 'id'>
type AssignmentForm = Omit<Assignment, 'id' | 'createdAt'>
interface PlanRequest {
  data?: AdminPlan
  loading: boolean
  error: string
  refresh: () => void
}

export function TeachingPlanEditor({
  classInfo,
  plan,
  resourcePath,
  submissionPath,
}: {
  classInfo: TrainingClass
  plan: PlanRequest
  resourcePath: string
  submissionPath: string
}) {
  const selectedClass = classInfo.id
  const toast = useToast()
  const [tab, setTab] = useState('lessons')
  const [lesson, setLesson] = useState<LessonForm>(),
    [lessonId, setLessonId] = useState<number>(),
    [assignment, setAssignment] = useState<AssignmentForm>(),
    [assignmentId, setAssignmentId] = useState<number>(),
    [grade, setGrade] = useState<Submission>(),
    [score, setScore] = useState(0),
    [feedback, setFeedback] = useState(''),
    [busy, setBusy] = useState(false)
  const [material, setMaterial] = useState<Assignment>()
  const attachmentBase = resourcePath.startsWith('/teacher')
    ? '/teacher/attachments'
    : '/admin/attachments'
  const p = plan.data
  function editLesson(l?: Lesson) {
    if (!selectedClass) return
    setLessonId(l?.id)
    setLesson(
      l
        ? {
            classId: l.classId,
            title: l.title,
            objective: l.objective,
            content: l.content,
            startAt: l.startAt,
            endAt: l.endAt,
            sortOrder: l.sortOrder,
          }
        : {
            classId: selectedClass,
            title: '',
            objective: '',
            content: '',
            startAt: (classInfo?.startDate || '') + 'T09:00',
            endAt: (classInfo?.startDate || '') + 'T12:00',
            sortOrder: (p?.lessons.length || 0) + 1,
          },
    )
  }
  function editAssignment(a?: Assignment) {
    if (!selectedClass) return
    setAssignmentId(a?.id)
    setAssignment(
      a
        ? {
            classId: a.classId,
            title: a.title,
            instructions: a.instructions,
            deadline: a.deadline,
            maxScore: a.maxScore,
          }
        : {
            classId: selectedClass,
            title: '',
            instructions: '',
            deadline: (classInfo?.endDate || '') + 'T18:00',
            maxScore: 100,
          },
    )
  }
  async function saveLesson(e: FormEvent) {
    e.preventDefault()
    if (!lesson) return
    setBusy(true)
    try {
      if (lessonId) await put(resourcePath + '/lessons/' + lessonId, lesson)
      else await post(resourcePath + '/lessons', lesson)
      setLesson(undefined)
      plan.refresh()
      toast('课时已保存')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function saveAssignment(e: FormEvent) {
    e.preventDefault()
    if (!assignment) return
    setBusy(true)
    try {
      if (assignmentId) await put(resourcePath + '/assignments/' + assignmentId, assignment)
      else await post(resourcePath + '/assignments', assignment)
      setAssignment(undefined)
      plan.refresh()
      toast('作业已保存')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function saveGrade(e: FormEvent) {
    e.preventDefault()
    if (!grade) return
    setBusy(true)
    try {
      await post(submissionPath + '/' + grade.id + '/grade', { score, feedback })
      toast('评分已提交，学员将收到通知')
      setGrade(undefined)
      plan.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <div className="learning-stats">
        <div className="stat-card">
          <span className="stat-icon blue">
            <BookOpen size={22} />
          </span>
          <div>
            <span>课时安排</span>
            <strong>{p?.lessons.length || 0}</strong>
          </div>
        </div>
        <div className="stat-card">
          <span className="stat-icon purple">
            <ClipboardCheck size={22} />
          </span>
          <div>
            <span>作业任务</span>
            <strong>{p?.assignments.length || 0}</strong>
          </div>
        </div>
        <div className="stat-card">
          <span className="stat-icon green">
            <Users size={22} />
          </span>
          <div>
            <span>累计课时签到</span>
            <strong>{p?.totalCompletions || 0}</strong>
          </div>
        </div>
      </div>
      <div className="admin-extended-tabs">
        {[
          ['lessons', '课时计划'],
          ['assignments', '作业管理'],
          ['submissions', '作业批改'],
        ].map(([k, v]) => (
          <button
            className={'pill ' + (tab === k ? 'selected' : '')}
            key={k}
            onClick={() => setTab(k)}
          >
            {v}
          </button>
        ))}
        {tab === 'lessons' && (
          <button className="button primary" onClick={() => editLesson()}>
            <Plus size={17} /> 新增课时
          </button>
        )}
        {tab === 'assignments' && (
          <button className="button primary" onClick={() => editAssignment()}>
            <Plus size={17} /> 布置作业
          </button>
        )}
      </div>
      <LoadState {...plan} retry={plan.refresh}>
        {tab === 'lessons' ? (
          <Table
            headers={['序号', '课时名称', '教学目标', '授课时间', '操作']}
            count={p?.lessons.length || 0}
          >
            {p?.lessons.map((l) => (
              <tr key={l.id}>
                <td>{l.sortOrder}</td>
                <td>
                  <strong>{l.title}</strong>
                  <small>课时 #{l.id}</small>
                </td>
                <td>{l.objective}</td>
                <td>
                  {dateTime(l.startAt)}
                  <small>结束 {dateTime(l.endAt)}</small>
                </td>
                <td>
                  <button className="button secondary" onClick={() => editLesson(l)}>
                    <Pencil size={14} /> 编辑
                  </button>
                </td>
              </tr>
            ))}
          </Table>
        ) : tab === 'assignments' ? (
          <Table
            headers={['作业名称', '截止日期', '满分', '提交次数', '操作']}
            count={p?.assignments.length || 0}
          >
            {p?.assignments.map((a) => (
              <tr key={a.id}>
                <td>
                  <strong>{a.title}</strong>
                  <small>作业 #{a.id}</small>
                </td>
                <td>{dateTime(a.deadline)}</td>
                <td>{a.maxScore}</td>
                <td>{p.submissions.filter((s) => s.submission.assignmentId === a.id).length}</td>
                <td>
                  <div className="button-group">
                    <button className="button secondary" onClick={() => editAssignment(a)}>
                      <Pencil size={14} /> 编辑
                    </button>
                    <button className="button secondary" onClick={() => setMaterial(a)}>
                      <Paperclip size={14} /> 任务附件
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </Table>
        ) : tab === 'submissions' ? (
          <Table
            headers={['学员', '作业', '提交时间', '状态', '评分', '操作']}
            count={p?.submissions.length || 0}
          >
            {p?.submissions.map(({ studentName, submission: s }) => (
              <tr key={s.id}>
                <td>{studentName}</td>
                <td>{p.assignments.find((a) => a.id === s.assignmentId)?.title}</td>
                <td>{dateTime(s.submittedAt)}</td>
                <td>
                  <Badge status={s.status} />
                </td>
                <td>{s.score ?? '—'}</td>
                <td>
                  <button
                    className="button secondary"
                    onClick={() => {
                      setGrade(s)
                      setScore(s.score || 0)
                      setFeedback(s.feedback || '')
                    }}
                  >
                    <Pencil size={14} /> 批改
                  </button>
                </td>
              </tr>
            ))}
          </Table>
        ) : null}
      </LoadState>
      {lesson && (
        <Modal
          title={lessonId ? '编辑课时' : '新增课时'}
          onClose={() => setLesson(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setLesson(undefined)}>
                取消
              </button>
              <button className="button primary" type="submit" form="lesson-form" disabled={busy}>
                保存课时
              </button>
            </>
          }
        >
          <form id="lesson-form" className="admin-form" onSubmit={saveLesson}>
            <label>
              课时名称
              <input
                required
                value={lesson.title}
                onChange={(e) => setLesson({ ...lesson, title: e.target.value })}
              />
            </label>
            <label>
              教学目标
              <input
                required
                value={lesson.objective}
                onChange={(e) => setLesson({ ...lesson, objective: e.target.value })}
              />
            </label>
            <label>
              教学内容
              <textarea
                required
                rows={5}
                value={lesson.content}
                onChange={(e) => setLesson({ ...lesson, content: e.target.value })}
              />
            </label>
            <div className="form-two">
              <label>
                开始时间
                <input
                  required
                  type="datetime-local"
                  value={lesson.startAt.slice(0, 16)}
                  onChange={(e) => setLesson({ ...lesson, startAt: e.target.value })}
                />
              </label>
              <label>
                结束时间
                <input
                  required
                  type="datetime-local"
                  value={lesson.endAt.slice(0, 16)}
                  onChange={(e) => setLesson({ ...lesson, endAt: e.target.value })}
                />
              </label>
            </div>
            <label>
              课时顺序
              <input
                required
                type="number"
                min={1}
                value={lesson.sortOrder}
                onChange={(e) => setLesson({ ...lesson, sortOrder: +e.target.value })}
              />
            </label>
          </form>
        </Modal>
      )}
      {assignment && (
        <Modal
          title={assignmentId ? '编辑作业' : '布置作业'}
          onClose={() => setAssignment(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setAssignment(undefined)}>
                取消
              </button>
              <button
                className="button primary"
                type="submit"
                form="assignment-form"
                disabled={busy}
              >
                保存作业
              </button>
            </>
          }
        >
          <form id="assignment-form" className="admin-form" onSubmit={saveAssignment}>
            <label>
              作业名称
              <input
                required
                value={assignment.title}
                onChange={(e) => setAssignment({ ...assignment, title: e.target.value })}
              />
            </label>
            <label>
              作业要求
              <textarea
                required
                rows={7}
                value={assignment.instructions}
                onChange={(e) => setAssignment({ ...assignment, instructions: e.target.value })}
              />
            </label>
            <div className="form-two">
              <label>
                截止时间
                <input
                  required
                  type="datetime-local"
                  value={assignment.deadline.slice(0, 16)}
                  onChange={(e) => setAssignment({ ...assignment, deadline: e.target.value })}
                />
              </label>
              <label>
                满分
                <input
                  required
                  type="number"
                  min={1}
                  value={assignment.maxScore}
                  onChange={(e) => setAssignment({ ...assignment, maxScore: +e.target.value })}
                />
              </label>
            </div>
          </form>
        </Modal>
      )}
      {material && (
        <MaterialEditor
          base={attachmentBase}
          id={material.id}
          title={material.title}
          onClose={() => setMaterial(undefined)}
        />
      )}
      {grade && (
        <Modal
          title="作业批改"
          onClose={() => setGrade(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setGrade(undefined)}>
                取消
              </button>
              <button className="button primary" type="submit" form="grade-form" disabled={busy}>
                提交批改
              </button>
            </>
          }
        >
          <div className="doc-body">{grade.content}</div>
          <SubmissionAttachments base={attachmentBase} id={grade.id} />
          <form id="grade-form" className="admin-form" onSubmit={saveGrade}>
            <label>
              得分（满分 {p?.assignments.find((a) => a.id === grade.assignmentId)?.maxScore}）
              <input
                required
                type="number"
                min={0}
                max={p?.assignments.find((a) => a.id === grade.assignmentId)?.maxScore || 100}
                value={score}
                onChange={(e) => setScore(+e.target.value)}
              />
            </label>
            <label>
              批改反馈
              <textarea
                required
                rows={4}
                value={feedback}
                onChange={(e) => setFeedback(e.target.value)}
                maxLength={2000}
              />
            </label>
          </form>
        </Modal>
      )}
    </>
  )
}
