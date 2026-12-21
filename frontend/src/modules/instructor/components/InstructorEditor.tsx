import { useState, type FormEvent } from 'react'
import { Modal, useToast } from '../../../shared/ui'
import { message } from '../../../shared/api'
import { instructorApi } from '../api'
import type { InstructorForm, InstructorProfile } from '../types'

const blank: InstructorForm = { displayName: '', specialty: '', email: '', phone: '', bio: '' }

export function InstructorEditor({
  teacher,
  onClose,
  onSaved,
}: {
  teacher?: InstructorProfile
  onClose: () => void
  onSaved: () => void
}) {
  const [form, setForm] = useState<InstructorForm>(
    teacher
      ? {
          displayName: teacher.displayName,
          specialty: teacher.specialty,
          email: teacher.email,
          phone: teacher.phone,
          bio: teacher.bio,
        }
      : blank,
  )
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  async function save(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    try {
      if (teacher) await instructorApi.update(teacher.id, form)
      else await instructorApi.create({ ...form, username, password })
      toast(teacher ? '讲师资料已更新' : '讲师账号已创建')
      onSaved()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <Modal
      title={teacher ? '编辑讲师资料' : '新增讲师账号'}
      onClose={onClose}
      footer={
        <>
          <button className="button secondary" onClick={onClose}>
            取消
          </button>
          <button className="button primary" form="instructor-form" type="submit" disabled={busy}>
            保存讲师
          </button>
        </>
      }
    >
      <form id="instructor-form" className="admin-form" onSubmit={save}>
        {!teacher && (
          <div className="form-two">
            <label>
              登录账号
              <input
                required
                pattern="[a-zA-Z0-9_]{3,40}"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="字母、数字、下划线"
              />
            </label>
            <label>
              初始密码
              <input
                required
                type="password"
                minLength={8}
                maxLength={100}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </label>
          </div>
        )}
        <div className="form-two">
          <label>
            讲师姓名
            <input
              required
              maxLength={60}
              value={form.displayName}
              onChange={(e) => setForm({ ...form, displayName: e.target.value })}
              readOnly={!!teacher?.classes.length}
            />
          </label>
          <label>
            授课专长
            <input
              required
              maxLength={100}
              value={form.specialty}
              onChange={(e) => setForm({ ...form, specialty: e.target.value })}
            />
          </label>
        </div>
        {teacher?.classes.length ? (
          <p className="muted">已有授课班级的讲师，请先解除班级分配再修改姓名。</p>
        ) : null}
        <div className="form-two">
          <label>
            联系电话
            <input
              required
              pattern="[0-9+ -]{6,30}"
              value={form.phone}
              onChange={(e) => setForm({ ...form, phone: e.target.value })}
            />
          </label>
          <label>
            电子邮箱
            <input
              required
              type="email"
              maxLength={100}
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
            />
          </label>
        </div>
        <label>
          讲师简介
          <textarea
            rows={4}
            maxLength={1000}
            value={form.bio}
            onChange={(e) => setForm({ ...form, bio: e.target.value })}
          />
        </label>
      </form>
    </Modal>
  )
}
