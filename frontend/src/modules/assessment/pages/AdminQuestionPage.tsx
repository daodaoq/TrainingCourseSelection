import { Pencil, Plus, Search, Trash2 } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { api, message } from '../../../shared/api'
import type { Course } from '../../../shared/types'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { assessmentApi } from '../api'
import type { Question } from '../types'

const typeLabels = { SINGLE: '单选题', MULTIPLE: '多选题', JUDGMENT: '判断题' }
const difficultyLabels = { EASY: '基础', MEDIUM: '中等', HARD: '较难' }
type Form = Omit<Question, 'id'>

export function AdminQuestionPage() {
  const courses = useRequest(() => api<Course[]>('/admin/courses'))
  const [courseId, setCourseId] = useState<number>(),
    [keyword, setKeyword] = useState(''),
    [form, setForm] = useState<Form>(),
    [editId, setEditId] = useState<number>(),
    [deleting, setDeleting] = useState<Question>(),
    [busy, setBusy] = useState(false)
  const request = useRequest(() => assessmentApi.questions(courseId), [courseId]),
    toast = useToast()
  const rows = (request.data || []).filter((q) => q.prompt.includes(keyword))
  function edit(question?: Question) {
    setEditId(question?.id)
    if (question) {
      const { id, ...rest } = question
      setForm({ ...rest, options: rest.options.map((o) => ({ ...o })), correct: [...rest.correct] })
    } else
      setForm({
        courseId: courseId || courses.data?.[0]?.id || 1,
        questionType: 'SINGLE',
        prompt: '',
        options: [
          { key: 'A', text: '' },
          { key: 'B', text: '' },
          { key: 'C', text: '' },
          { key: 'D', text: '' },
        ],
        correct: [],
        explanation: '',
        difficulty: 'EASY',
      })
  }
  function typeChange(type: Question['questionType']) {
    if (!form) return
    setForm({
      ...form,
      questionType: type,
      correct: [],
      options:
        type === 'JUDGMENT'
          ? [
              { key: 'A', text: '正确' },
              { key: 'B', text: '错误' },
            ]
          : [
              { key: 'A', text: '' },
              { key: 'B', text: '' },
              { key: 'C', text: '' },
              { key: 'D', text: '' },
            ],
    })
  }
  function toggleCorrect(key: string) {
    if (!form) return
    const correct =
      form.questionType === 'MULTIPLE'
        ? form.correct.includes(key)
          ? form.correct.filter((x) => x !== key)
          : [...form.correct, key]
        : [key]
    setForm({ ...form, correct })
  }
  async function save(e: FormEvent) {
    e.preventDefault()
    if (!form || !form.correct.length) return
    setBusy(true)
    try {
      await assessmentApi.saveQuestion(editId, form)
      setForm(undefined)
      request.refresh()
      toast('题目已保存')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function remove() {
    if (!deleting) return
    try {
      await assessmentApi.deleteQuestion(deleting.id)
      setDeleting(undefined)
      request.refresh()
      toast('题目已删除')
    } catch (e) {
      toast(message(e), 'error')
    }
  }
  return (
    <>
      <PageHeader
        title="考试题库"
        description="维护课程题目、题型、标准答案和知识点解析。"
        action={
          <button className="button primary" onClick={() => edit()}>
            <Plus size={18} /> 新增题目
          </button>
        }
      />
      <div className="filter-panel inline-filter">
        <div className="search-input">
          <Search size={18} />
          <input
            placeholder="搜索题目关键字"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
          />
        </div>
        <select
          value={courseId || ''}
          onChange={(e) => setCourseId(e.target.value ? +e.target.value : undefined)}
        >
          <option value="">全部课程</option>
          {courses.data?.map((c) => (
            <option key={c.id} value={c.id}>
              {c.title}
            </option>
          ))}
        </select>
      </div>
      <LoadState {...request} retry={request.refresh}>
        <AdminTable
          headers={['题目编号／内容', '所属课程', '题型', '难度', '正确答案', '操作']}
          count={rows.length}
        >
          {rows.map((q) => (
            <tr key={q.id}>
              <td className="wrap-cell">
                <strong>{q.prompt}</strong>
                <small>题目 #{q.id}</small>
              </td>
              <td>{courses.data?.find((c) => c.id === q.courseId)?.title}</td>
              <td>{typeLabels[q.questionType]}</td>
              <td>
                <span className="tag">{difficultyLabels[q.difficulty]}</span>
              </td>
              <td>{q.correct.join('、')}</td>
              <td>
                <div className="button-group">
                  <button className="button secondary" onClick={() => edit(q)}>
                    <Pencil size={14} /> 编辑
                  </button>
                  {q.id > 6 && (
                    <button
                      className="icon-button danger"
                      title="删除题目"
                      onClick={() => setDeleting(q)}
                    >
                      <Trash2 size={16} />
                    </button>
                  )}
                </div>
              </td>
            </tr>
          ))}
        </AdminTable>
      </LoadState>
      {form && (
        <Modal
          title={editId ? '编辑题目' : '新增题目'}
          onClose={() => setForm(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setForm(undefined)}>
                取消
              </button>
              <button
                type="submit"
                form="question-form"
                className="button primary"
                disabled={busy || !form.correct.length}
              >
                保存题目
              </button>
            </>
          }
        >
          <form className="admin-form" id="question-form" onSubmit={save}>
            <label>
              所属课程
              <select
                value={form.courseId}
                disabled={!!editId}
                onChange={(e) => setForm({ ...form, courseId: +e.target.value })}
              >
                {courses.data?.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.title}
                  </option>
                ))}
              </select>
            </label>
            <div className="form-two">
              <label>
                题型
                <select
                  value={form.questionType}
                  onChange={(e) => typeChange(e.target.value as Question['questionType'])}
                >
                  {Object.entries(typeLabels).map(([k, v]) => (
                    <option key={k} value={k}>
                      {v}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                难度
                <select
                  value={form.difficulty}
                  onChange={(e) =>
                    setForm({ ...form, difficulty: e.target.value as Question['difficulty'] })
                  }
                >
                  {Object.entries(difficultyLabels).map(([k, v]) => (
                    <option key={k} value={k}>
                      {v}
                    </option>
                  ))}
                </select>
              </label>
            </div>
            <label>
              题目内容
              <textarea
                required
                rows={3}
                value={form.prompt}
                onChange={(e) => setForm({ ...form, prompt: e.target.value })}
              />
            </label>
            <div className="field-label">
              选项（勾选正确答案）
              <div className="option-editor">
                {form.options.map((option, i) => (
                  <div key={option.key}>
                    <input
                      type={form.questionType === 'MULTIPLE' ? 'checkbox' : 'radio'}
                      checked={form.correct.includes(option.key)}
                      name="correct"
                      onChange={() => toggleCorrect(option.key)}
                    />
                    <strong>{option.key}</strong>
                    <input
                      required
                      value={option.text}
                      onChange={(e) =>
                        setForm({
                          ...form,
                          options: form.options.map((x, j) =>
                            i === j ? { ...x, text: e.target.value } : x,
                          ),
                        })
                      }
                    />
                  </div>
                ))}
              </div>
            </div>
            <label>
              答题解析
              <textarea
                required
                rows={4}
                value={form.explanation}
                onChange={(e) => setForm({ ...form, explanation: e.target.value })}
              />
            </label>
          </form>
        </Modal>
      )}
      {deleting && (
        <Modal
          title="删除题目"
          onClose={() => setDeleting(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setDeleting(undefined)}>
                取消
              </button>
              <button className="button danger-button" onClick={remove}>
                确认删除
              </button>
            </>
          }
        >
          <p>{deleting.prompt}</p>
          <div className="notice">已被试卷引用的题目不能删除。</div>
        </Modal>
      )}
    </>
  )
}
