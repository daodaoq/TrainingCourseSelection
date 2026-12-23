import { useState, type FormEvent } from 'react'
import { FilePicker } from '../../../shared/FilePicker'
import { message } from '../../../shared/api'
import { Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { resourceApi } from '../api'
import {
  categoryLabels,
  fileSize,
  type CourseResource,
  type ResourceCategory,
  type ResourceOptions,
} from '../types'

export function ResourceEditor({
  endpoint,
  teacher,
  options,
  existing,
  initialCourse,
  initialClass,
  onClose,
  onSaved,
}: {
  endpoint: string
  teacher: boolean
  options: ResourceOptions
  existing?: CourseResource
  initialCourse?: number
  initialClass?: number
  onClose: () => void
  onSaved: () => void
}) {
  const client = resourceApi(endpoint)
  const toast = useToast()
  const [title, setTitle] = useState(existing?.title || '')
  const [description, setDescription] = useState(existing?.description || '')
  const [category, setCategory] = useState<ResourceCategory>(existing?.category || 'DOCUMENT')
  const [courseId, setCourseId] = useState(
    existing?.courseId || initialCourse || options.courses[0]?.id || 0,
  )
  const [classId, setClassId] = useState(existing?.classId || initialClass || 0)
  const [lessonId, setLessonId] = useState(existing?.lessonId || 0)
  const [file, setFile] = useState<File>()
  const [busy, setBusy] = useState(false)
  const lessons = useRequest(
    () => (classId ? client.lessons(classId) : Promise.resolve([])),
    [classId, endpoint],
  )
  const classes = options.classes.filter((c) => c.courseId === courseId)

  async function save(event: FormEvent) {
    event.preventDefault()
    if (!existing && (!file || !courseId || (teacher && !classId))) {
      toast('请完整选择资源范围和文件', 'error')
      return
    }
    setBusy(true)
    try {
      if (existing) {
        await client.update(existing.id, { title, description, category })
      } else if (file) {
        if (file.size > 32 * 1024 * 1024) throw new Error('课程资源最大 32 MB')
        const form = new FormData()
        form.append('courseId', String(courseId))
        if (classId) form.append('classId', String(classId))
        if (lessonId) form.append('lessonId', String(lessonId))
        form.append('title', title)
        form.append('description', description)
        form.append('category', category)
        form.append('file', file)
        await client.upload(form)
      }
      toast(existing ? '资源信息已保存' : '已上传为草稿，请发布后供学员查看')
      onSaved()
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal
      title={existing ? '编辑课程资源' : '上传课程资源'}
      onClose={() => {
        if (!busy) onClose()
      }}
      help="单文件最大 32 MB；PDF、PNG、JPEG、MP4 支持预览。上传后先保存为草稿，发布后符合学习权限的学员才能读取。"
      footer={
        <>
          <button className="button secondary" disabled={busy} onClick={onClose}>
            取消
          </button>
          <button
            className="button primary"
            type="submit"
            form="resource-editor-form"
            disabled={busy}
          >
            {busy ? '处理中…' : '保存'}
          </button>
        </>
      }
    >
      <form id="resource-editor-form" className="admin-form" onSubmit={save}>
        <label>
          资源标题
          <input
            required
            maxLength={160}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
        </label>
        <div className="form-two">
          <label>
            资源类型
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value as ResourceCategory)}
            >
              {Object.entries(categoryLabels).map(([key, value]) => (
                <option key={key} value={key}>
                  {value}
                </option>
              ))}
            </select>
          </label>
          <label>
            所属课程
            <select
              required
              disabled={!!existing}
              value={courseId || ''}
              onChange={(e) => {
                setCourseId(Number(e.target.value))
                setClassId(0)
                setLessonId(0)
              }}
            >
              <option value="">请选择课程</option>
              {options.courses.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.title}
                </option>
              ))}
            </select>
          </label>
        </div>
        <div className="form-two">
          <label>
            适用班级
            <select
              required={teacher}
              disabled={!!existing}
              value={classId || ''}
              onChange={(e) => {
                setClassId(Number(e.target.value))
                setLessonId(0)
              }}
            >
              <option value="">{teacher ? '请选择授课班级' : '课程通用（全部已报名班级）'}</option>
              {classes.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </label>
          <label>
            关联课时
            <select
              value={lessonId || ''}
              disabled={!classId || !!existing || lessons.loading}
              onChange={(e) => setLessonId(Number(e.target.value))}
            >
              <option value="">班级通用</option>
              {(lessons.data || []).map((l) => (
                <option key={l.id} value={l.id}>
                  {l.title}
                </option>
              ))}
            </select>
          </label>
        </div>
        <label>
          资源说明
          <textarea
            rows={3}
            maxLength={1000}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
        </label>
        {!existing && (
          <div className="field-label">
            资源文件
            <FilePicker
              label="选择资源文件"
              files={file ? [file] : []}
              maxFiles={1}
              maxBytes={32 * 1024 * 1024}
              disabled={busy}
              onChange={([chosen]) => {
                setFile(chosen)
                if (chosen && !title) setTitle(chosen.name.replace(/\.[^.]+$/, '').slice(0, 160))
              }}
            />
          </div>
        )}
        {existing && (
          <p className="muted">
            文件：{existing.fileName} · {fileSize(existing.sizeBytes)}
          </p>
        )}
      </form>
    </Modal>
  )
}
