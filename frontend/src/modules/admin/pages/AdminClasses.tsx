import { Pencil, Plus, Trash2 } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { api, message, post, put } from '../../../shared/api'
import type { Course, TrainingClass } from '../../../shared/types'
import { Badge, LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { ClassForm, Filter, matches, Table } from '../components/AdminPageShared'

export function AdminClasses() {
  const r = useRequest(() =>
      Promise.all([api<TrainingClass[]>('/admin/classes'), api<Course[]>('/admin/courses')]),
    ),
    toast = useToast(),
    [keyword, setKeyword] = useState(''),
    [form, setForm] = useState<ClassForm>(),
    [id, setId] = useState<number>(),
    [busy, setBusy] = useState(false),
    [removeId, setRemoveId] = useState<number>()
  const [plans, courses] = r.data || [[], []],
    rows = plans.filter((c) => matches(keyword, c.name, c.courseTitle, c.instructor, c.format))
  const set = (key: keyof ClassForm, v: string | number) =>
    setForm((f) => (f ? { ...f, [key]: v } : f))
  function edit(c?: TrainingClass) {
    setId(c?.id)
    setForm(
      c
        ? {
            courseId: c.courseId,
            name: c.name,
            instructor: c.instructor,
            location: c.location,
            format: c.format,
            schedule: c.schedule,
            startDate: c.startDate,
            endDate: c.endDate,
            capacity: c.capacity,
          }
        : {
            courseId: courses[0]?.id || 1,
            name: '',
            instructor: '',
            location: '在线直播教室',
            format: '线上',
            schedule: '',
            startDate: '',
            endDate: '',
            capacity: 20,
          },
    )
  }
  async function save(e: FormEvent) {
    e.preventDefault()
    if (!form) return
    setBusy(true)
    try {
      if (id) await put('/admin/classes/' + id, form)
      else await post('/admin/classes', form)
      setForm(undefined)
      r.refresh()
      toast('班级已保存')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader
        title="班级管理"
        description="维护开班计划、教师、授课安排和学位容量。"
        action={
          <button className="button primary" onClick={() => edit()}>
            <Plus size={18} /> 新增班级
          </button>
        }
      />
      <Filter
        value={keyword}
        onChange={setKeyword}
        count={rows.length}
        placeholder="搜索班级、课程、教师…"
      />
      <LoadState {...r} retry={r.refresh}>
        <Table
          headers={['班级／课程', '开班日期', '教师／形式', '学位占用', '招生状态', '操作']}
          count={rows.length}
        >
          {rows.map((c) => (
            <tr key={c.id}>
              <td>
                <strong>{c.name}</strong>
                <small>
                  {c.courseTitle} · #{c.id}
                </small>
              </td>
              <td>
                {c.startDate}
                <small>至 {c.endDate}</small>
              </td>
              <td>
                {c.instructor}
                <small>
                  {c.format} · {c.location}
                </small>
              </td>
              <td>
                <strong>
                  {c.taken} / {c.capacity}
                </strong>
                <small>剩余 {c.remaining} 席</small>
              </td>
              <td>
                <Badge status={c.status} />
              </td>
              <td>
                <div className="button-group">
                  <button className="button secondary" onClick={() => edit(c)}>
                    <Pencil size={14} /> 编辑
                  </button>
                  {c.id > 114 && (
                    <button
                      className="icon-button danger"
                      aria-label="删除班级"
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
          title="删除班级"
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
                    await api('/admin/classes/' + removeId, { method: 'DELETE' })
                    setRemoveId(undefined)
                    r.refresh()
                    toast('班级已删除')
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
          <p>确认删除此班级？有报名或学习记录的班级不能删除。</p>
        </Modal>
      )}
      {form && (
        <Modal
          title={id ? '编辑班级' : '新增班级'}
          onClose={() => setForm(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setForm(undefined)}>
                取消
              </button>
              <button className="button primary" type="submit" form="class-form" disabled={busy}>
                {busy ? '保存中…' : '保存班级'}
              </button>
            </>
          }
        >
          <form className="admin-form" id="class-form" onSubmit={save}>
            <label>
              所属课程
              <select value={form.courseId} onChange={(e) => set('courseId', +e.target.value)}>
                {courses.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.title}
                  </option>
                ))}
              </select>
            </label>
            <label>
              班级名称
              <input required value={form.name} onChange={(e) => set('name', e.target.value)} />
            </label>
            <div className="form-two">
              <label>
                授课教师
                <input
                  required
                  value={form.instructor}
                  onChange={(e) => set('instructor', e.target.value)}
                />
              </label>
              <label>
                授课形式
                <select value={form.format} onChange={(e) => set('format', e.target.value)}>
                  <option>线上</option>
                  <option>线下</option>
                </select>
              </label>
            </div>
            <label>
              授课地点
              <input
                required
                value={form.location}
                onChange={(e) => set('location', e.target.value)}
              />
            </label>
            <label>
              上课时间
              <input
                required
                value={form.schedule}
                onChange={(e) => set('schedule', e.target.value)}
              />
            </label>
            <div className="form-two">
              <label>
                开始日期
                <input
                  required
                  type="date"
                  value={form.startDate}
                  onChange={(e) => set('startDate', e.target.value)}
                />
              </label>
              <label>
                结束日期
                <input
                  required
                  type="date"
                  value={form.endDate}
                  onChange={(e) => set('endDate', e.target.value)}
                />
              </label>
            </div>
            <label>
              学位容量
              <input
                required
                type="number"
                min={1}
                value={form.capacity}
                onChange={(e) => set('capacity', +e.target.value)}
              />
            </label>
            <div className="notice">修改班级时，容量不得小于当前已占用学位。</div>
          </form>
        </Modal>
      )}
    </>
  )
}
