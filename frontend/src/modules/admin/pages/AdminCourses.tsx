import { Pencil, Plus, Trash2 } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { api, message, money, post, put } from '../../../shared/api'
import type { Course } from '../../../shared/types'
import { CourseIcon, LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { CourseForm, Filter, Table, blankCourse, matches } from '../components/AdminPageShared'

export function AdminCourses() {
  const r = useRequest(() => api<Course[]>('/admin/courses')),
    toast = useToast(),
    [keyword, setKeyword] = useState(''),
    [form, setForm] = useState<CourseForm>(),
    [id, setId] = useState<number>(),
    [busy, setBusy] = useState(false),
    [removeId, setRemoveId] = useState<number>()
  const rows = (r.data || []).filter((c) => matches(keyword, c.title, c.category, c.level))
  function edit(c?: Course) {
    setId(c?.id)
    if (c) {
      const { id, ...fields } = c
      setForm(fields)
    } else setForm({ ...blankCourse })
  }
  const set = (key: keyof CourseForm, v: string | number) =>
    setForm((f) => (f ? { ...f, [key]: v } : f))
  async function save(e: FormEvent) {
    e.preventDefault()
    if (!form) return
    setBusy(true)
    try {
      if (id) await put('/admin/courses/' + id, form)
      else await post('/admin/courses', form)
      setForm(undefined)
      r.refresh()
      toast('课程已保存')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader
        title="课程管理"
        description="维护培训课程体系、分类、课程介绍、学时与收费标准。"
        action={
          <button className="button primary" onClick={() => edit()}>
            <Plus size={18} /> 新增课程
          </button>
        }
      />
      <Filter value={keyword} onChange={setKeyword} count={rows.length} />
      <LoadState {...r} retry={r.refresh}>
        <Table headers={['课程', '分类', '难度', '学时', '培训价格', '操作']} count={rows.length}>
          {rows.map((c) => (
            <tr key={c.id}>
              <td>
                <div className="table-course">
                  <CourseIcon icon={c.icon} color={c.color} size="small" />
                  <div>
                    <strong>{c.title}</strong>
                    <small>课程 #{c.id}</small>
                  </div>
                </div>
              </td>
              <td>{c.category}</td>
              <td>
                <span className="tag">{c.level}</span>
              </td>
              <td>{c.hours} 学时</td>
              <td>{money(c.price)}</td>
              <td>
                <div className="button-group">
                  <button className="button secondary" onClick={() => edit(c)}>
                    <Pencil size={14} /> 编辑
                  </button>
                  {c.id > 8 && (
                    <button
                      className="icon-button danger"
                      aria-label="删除课程"
                      onClick={() => setRemoveId(c.id)}
                    >
                      <Trash2 size={17} />
                    </button>
                  )}
                </div>
              </td>
            </tr>
          ))}
        </Table>
      </LoadState>
      {removeId && (
        <Modal
          title="删除课程"
          onClose={() => setRemoveId(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setRemoveId(undefined)}>
                取消
              </button>
              <button
                className="button danger-button"
                onClick={async () => {
                  try {
                    await api('/admin/courses/' + removeId, { method: 'DELETE' })
                    setRemoveId(undefined)
                    r.refresh()
                    toast('课程已删除')
                  } catch (e) {
                    toast(message(e), 'error')
                  }
                }}
              >
                确认删除
              </button>
            </>
          }
        >
          <p>确认删除此课程？存在班级或历史业务记录的课程不能删除。</p>
        </Modal>
      )}
      {form && (
        <Modal
          title={id ? '编辑课程' : '新增课程'}
          onClose={() => setForm(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setForm(undefined)}>
                取消
              </button>
              <button type="submit" form="course-form" className="button primary" disabled={busy}>
                {busy ? '保存中…' : '保存课程'}
              </button>
            </>
          }
        >
          <form id="course-form" onSubmit={save} className="admin-form">
            <label>
              课程名称
              <input
                required
                maxLength={100}
                value={form.title}
                onChange={(e) => set('title', e.target.value)}
              />
            </label>
            <div className="form-two">
              <label>
                分类
                <input
                  required
                  value={form.category}
                  onChange={(e) => set('category', e.target.value)}
                />
              </label>
              <label>
                难度
                <select value={form.level} onChange={(e) => set('level', e.target.value)}>
                  <option>入门</option>
                  <option>进阶</option>
                </select>
              </label>
            </div>
            <div className="form-two">
              <label>
                学时
                <input
                  required
                  type="number"
                  min={1}
                  value={form.hours}
                  onChange={(e) => set('hours', +e.target.value)}
                />
              </label>
              <label>
                价格（元）
                <input
                  required
                  type="number"
                  min={0.01}
                  step=".01"
                  value={form.price}
                  onChange={(e) => set('price', +e.target.value)}
                />
              </label>
            </div>
            <label>
              一句话简介
              <input
                required
                maxLength={255}
                value={form.summary}
                onChange={(e) => set('summary', e.target.value)}
              />
            </label>
            <label>
              课程描述
              <textarea
                required
                rows={3}
                value={form.description}
                onChange={(e) => set('description', e.target.value)}
              />
            </label>
            <label>
              适合人群
              <input
                required
                maxLength={255}
                value={form.audience}
                onChange={(e) => set('audience', e.target.value)}
              />
            </label>
            <label>
              教学大纲（使用 | 分隔章节）
              <textarea
                required
                rows={3}
                value={form.syllabus}
                onChange={(e) => set('syllabus', e.target.value)}
              />
            </label>
            <div className="form-two">
              <label>
                课程图标
                <select value={form.icon} onChange={(e) => set('icon', e.target.value)}>
                  {[
                    'code',
                    'chart',
                    'sparkles',
                    'video',
                    'palette',
                    'calculator',
                    'cloud',
                    'languages',
                  ].map((v) => (
                    <option key={v}>{v}</option>
                  ))}
                </select>
              </label>
              <label>
                主题颜色
                <select value={form.color} onChange={(e) => set('color', e.target.value)}>
                  {['blue', 'green', 'purple', 'orange', 'pink', 'teal'].map((v) => (
                    <option key={v}>{v}</option>
                  ))}
                </select>
              </label>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
