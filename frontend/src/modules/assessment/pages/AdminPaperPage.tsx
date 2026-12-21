import { Eye, Pencil, Plus, Trash2 } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { api, dateTime, message } from '../../../shared/api'
import type { TrainingClass } from '../../../shared/types'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { assessmentApi } from '../api'
import type { AdminExamResult, ExamPaper, PaperItemRequest, PaperView } from '../types'

type Form = Omit<ExamPaper, 'id' | 'status' | 'totalScore'> & { items: PaperItemRequest[] }

export function AdminPaperPage() {
  const classes = useRequest(() => api<TrainingClass[]>('/admin/classes'))
  const [classId, setClassId] = useState<number>(),
    request = useRequest(() => assessmentApi.papers(classId), [classId]),
    toast = useToast()
  const [form, setForm] = useState<Form>(),
    [editId, setEditId] = useState<number>(),
    [busy, setBusy] = useState(false),
    [operation, setOperation] = useState<{
      paper: PaperView
      type: 'publish' | 'close' | 'delete'
    }>(),
    [results, setResults] = useState<AdminExamResult[]>(),
    [resultTitle, setResultTitle] = useState('')
  const courseId = classes.data?.find((c) => c.id === form?.classId)?.courseId
  const questions = useRequest(
    () => (courseId ? assessmentApi.questions(courseId) : Promise.resolve([])),
    [courseId],
  )
  const total = form?.items.reduce((n, i) => n + i.points, 0) || 0
  function edit(p?: PaperView) {
    setEditId(p?.paper.id)
    if (p) {
      const { id, status, totalScore, ...fields } = p.paper
      setForm({ ...fields, items: p.items.map((x) => ({ ...x })) })
    } else {
      const c = classes.data?.find((x) => x.id === classId) || classes.data?.[0]
      if (c)
        setForm({
          classId: c.id,
          title: '',
          instructions: '请独立完成考试。',
          durationMinutes: 30,
          passScore: 60,
          maxAttempts: 2,
          required: false,
          startAt: c.startDate + 'T09:00',
          endAt: c.endDate + 'T18:00',
          items: [],
        })
    }
  }
  function toggle(questionId: number) {
    if (!form) return
    setForm({
      ...form,
      items: form.items.some((x) => x.questionId === questionId)
        ? form.items.filter((x) => x.questionId !== questionId)
        : [...form.items, { questionId, points: 10 }],
    })
  }
  async function save(e: FormEvent) {
    e.preventDefault()
    if (!form) return
    setBusy(true)
    try {
      await assessmentApi.savePaper(editId, form)
      setForm(undefined)
      request.refresh()
      toast('试卷已保存')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function execute() {
    if (!operation) return
    try {
      if (operation.type === 'publish') await assessmentApi.publish(operation.paper.paper.id)
      else if (operation.type === 'close') await assessmentApi.close(operation.paper.paper.id)
      else await assessmentApi.deletePaper(operation.paper.paper.id)
      toast('试卷状态已更新')
      setOperation(undefined)
      request.refresh()
    } catch (e) {
      toast(message(e), 'error')
    }
  }
  async function viewResults(p: PaperView) {
    try {
      setResultTitle(p.paper.title)
      setResults(await assessmentApi.results(p.paper.id))
    } catch (e) {
      toast(message(e), 'error')
    }
  }
  return (
    <>
      <PageHeader
        title="试卷与考试管理"
        description="从题库组卷、配置考试时间、发布必考测验并查看自动判分结果。"
        action={
          <button className="button primary" onClick={() => edit()}>
            <Plus size={17} /> 创建试卷
          </button>
        }
      />
      <div className="filter-panel inline-filter">
        <span className="muted">筛选班级</span>
        <select
          value={classId || ''}
          onChange={(e) => setClassId(e.target.value ? +e.target.value : undefined)}
        >
          <option value="">全部班级</option>
          {classes.data?.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
      </div>
      <LoadState {...request} retry={request.refresh}>
        <AdminTable
          headers={['试卷', '考试安排', '题数／满分', '尝试／通过', '状态', '操作']}
          count={request.data?.length || 0}
        >
          {request.data?.map((p) => (
            <tr key={p.paper.id}>
              <td>
                <strong>{p.paper.title}</strong>
                <small>
                  {p.className} · {p.paper.required ? '必考' : '练习'}
                </small>
              </td>
              <td>
                {dateTime(p.paper.startAt)}
                <small>至 {dateTime(p.paper.endAt)}</small>
              </td>
              <td>
                {p.items.length} 题 / {p.paper.totalScore} 分
              </td>
              <td>
                {p.attempts} / {p.passedAttempts}
              </td>
              <td>
                <span
                  className={
                    'badge ' +
                    (p.paper.status === 'PUBLISHED'
                      ? 'open'
                      : p.paper.status === 'DRAFT'
                        ? 'pending'
                        : 'ended')
                  }
                >
                  <span className="badge-dot" />
                  {p.paper.status === 'DRAFT'
                    ? '草稿'
                    : p.paper.status === 'PUBLISHED'
                      ? '已发布'
                      : '已关闭'}
                </span>
              </td>
              <td>
                <div className="button-group">
                  {p.paper.status === 'DRAFT' && (
                    <>
                      <button className="button secondary" onClick={() => edit(p)}>
                        <Pencil size={14} /> 编辑
                      </button>
                      <button
                        className="button primary"
                        onClick={() => setOperation({ paper: p, type: 'publish' })}
                      >
                        发布
                      </button>
                      <button
                        className="icon-button danger"
                        onClick={() => setOperation({ paper: p, type: 'delete' })}
                      >
                        <Trash2 size={15} />
                      </button>
                    </>
                  )}
                  {p.paper.status === 'PUBLISHED' && (
                    <button
                      className="button secondary"
                      onClick={() => setOperation({ paper: p, type: 'close' })}
                    >
                      关闭
                    </button>
                  )}
                  <button className="button secondary" onClick={() => viewResults(p)}>
                    <Eye size={14} /> 成绩
                  </button>
                </div>
              </td>
            </tr>
          ))}
        </AdminTable>
      </LoadState>
      {form && (
        <Modal
          title={editId ? '编辑试卷' : '创建试卷'}
          onClose={() => setForm(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setForm(undefined)}>
                取消
              </button>
              <button
                type="submit"
                form="paper-form"
                className="button primary"
                disabled={busy || !form.items.length || form.passScore > total}
              >
                保存草稿
              </button>
            </>
          }
        >
          <form id="paper-form" className="admin-form" onSubmit={save}>
            <label>
              对应班级
              <select
                value={form.classId}
                onChange={(e) => {
                  const c = classes.data?.find((x) => x.id === +e.target.value)
                  if (c)
                    setForm({
                      ...form,
                      classId: c.id,
                      startAt: c.startDate + 'T09:00',
                      endAt: c.endDate + 'T18:00',
                      items: [],
                    })
                }}
              >
                {classes.data?.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </label>
            <label>
              试卷名称
              <input
                required
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
              />
            </label>
            <label>
              考试须知
              <textarea
                required
                rows={3}
                value={form.instructions}
                onChange={(e) => setForm({ ...form, instructions: e.target.value })}
              />
            </label>
            <div className="form-two">
              <label>
                开始时间
                <input
                  required
                  type="datetime-local"
                  value={form.startAt.slice(0, 16)}
                  onChange={(e) => setForm({ ...form, startAt: e.target.value })}
                />
              </label>
              <label>
                结束时间
                <input
                  required
                  type="datetime-local"
                  value={form.endAt.slice(0, 16)}
                  onChange={(e) => setForm({ ...form, endAt: e.target.value })}
                />
              </label>
            </div>
            <div className="form-two">
              <label>
                考试时长（分钟）
                <input
                  required
                  type="number"
                  min={1}
                  max={180}
                  value={form.durationMinutes}
                  onChange={(e) => setForm({ ...form, durationMinutes: +e.target.value })}
                />
              </label>
              <label>
                最大尝试次数
                <input
                  required
                  type="number"
                  min={1}
                  max={10}
                  value={form.maxAttempts}
                  onChange={(e) => setForm({ ...form, maxAttempts: +e.target.value })}
                />
              </label>
            </div>
            <div className="form-two">
              <label>
                及格分
                <input
                  required
                  type="number"
                  min={1}
                  value={form.passScore}
                  onChange={(e) => setForm({ ...form, passScore: +e.target.value })}
                />
              </label>
              <label>
                结业必考
                <select
                  value={form.required ? 'yes' : 'no'}
                  onChange={(e) => setForm({ ...form, required: e.target.value === 'yes' })}
                >
                  <option value="no">否</option>
                  <option value="yes">是</option>
                </select>
              </label>
            </div>
            <h3 className="modal-subtitle">
              选题组卷 · {form.items.length} 题 · {total} 分
            </h3>
            <div className="paper-question-select">
              {questions.data?.length ? (
                questions.data.map((q) => {
                  const item = form.items.find((x) => x.questionId === q.id)
                  return (
                    <div className={'paper-question-option ' + (item ? 'selected' : '')} key={q.id}>
                      <input type="checkbox" checked={!!item} onChange={() => toggle(q.id)} />
                      <span>{q.prompt}</span>
                      {item && (
                        <input
                          type="number"
                          min={1}
                          max={100}
                          value={item.points}
                          onChange={(e) =>
                            setForm({
                              ...form,
                              items: form.items.map((x) =>
                                x.questionId === q.id ? { ...x, points: +e.target.value } : x,
                              ),
                            })
                          }
                        />
                      )}
                    </div>
                  )
                })
              ) : (
                <p className="muted">该课程尚无题目，请先维护题库。</p>
              )}
            </div>
          </form>
        </Modal>
      )}
      {operation && (
        <Modal
          title="确认试卷操作"
          onClose={() => setOperation(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setOperation(undefined)}>
                取消
              </button>
              <button className="button primary" onClick={execute}>
                确认
              </button>
            </>
          }
        >
          <p>
            {operation.paper.paper.title} ·{' '}
            {operation.type === 'publish'
              ? '发布后不能再编辑题目快照。'
              : operation.type === 'close'
                ? '关闭后将停止新考试。'
                : '删除草稿试卷。'}
          </p>
        </Modal>
      )}
      {results && (
        <Modal title={resultTitle + ' · 成绩记录'} onClose={() => setResults(undefined)}>
          <AdminTable headers={['学员', '尝试', '得分', '状态']} count={results.length}>
            {results.map((r) => (
              <tr key={r.attempt.id}>
                <td>{r.studentName}</td>
                <td>{r.attempt.attemptNo}</td>
                <td>{r.attempt.score ?? '—'}</td>
                <td>
                  {r.attempt.passed
                    ? '已通过'
                    : r.attempt.status === 'EXPIRED'
                      ? '已过期'
                      : r.attempt.status === 'SUBMITTED'
                        ? '未通过'
                        : '考试中'}
                </td>
              </tr>
            ))}
          </AdminTable>
        </Modal>
      )}
    </>
  )
}
