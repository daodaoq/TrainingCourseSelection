import { useState } from 'react'
import { Plus, X } from 'lucide-react'
import { Modal, LoadState, useToast } from '../../../shared/ui'
import { api, message } from '../../../shared/api'
import type { TrainingClass } from '../../../shared/types'
import { useRequest } from '../../../shared/useRequest'
import { instructorApi } from '../api'
import type { InstructorProfile } from '../types'

export function ClassAssignment({
  teacher,
  instructors,
  onClose,
  onChanged,
}: {
  teacher: InstructorProfile
  instructors: InstructorProfile[]
  onClose: () => void
  onChanged: () => void
}) {
  const request = useRequest(() => api<TrainingClass[]>('/admin/classes'))
  const [classId, setClassId] = useState<number>()
  const [busy, setBusy] = useState(false)
  const [remove, setRemove] = useState<TrainingClass>()
  const toast = useToast()
  const owner = new Map(
    instructors.flatMap((t) => t.classes.map((c) => [c.id, t.displayName] as const)),
  )
  const candidates = (request.data || []).filter((c) => !owner.has(c.id) && c.status !== 'ENDED')
  const selected = candidates.find((c) => c.id === classId)
  async function assign() {
    if (!selected) return
    setBusy(true)
    try {
      await instructorApi.assign(teacher.id, selected.id)
      setClassId(undefined)
      onChanged()
      toast('已分配班级')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function unassign() {
    if (!remove) return
    setBusy(true)
    try {
      await instructorApi.unassign(remove.id)
      setRemove(undefined)
      onChanged()
      toast('已解除班级分配')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <Modal title={teacher.displayName + ' · 授课班级'} onClose={onClose}>
      <div className="instructor-assigned-list">
        {teacher.classes.length ? (
          teacher.classes.map((c) => (
            <div key={c.id} className="instructor-assigned-item">
              <div>
                <strong>{c.name}</strong>
                <small>
                  {c.courseTitle} · {c.startDate} — {c.endDate}
                </small>
              </div>
              <button className="button secondary" disabled={busy} onClick={() => setRemove(c)}>
                <X size={15} /> 解除
              </button>
            </div>
          ))
        ) : (
          <p className="muted">当前暂无已分配的班级。</p>
        )}
      </div>
      {remove && (
        <div className="instructor-confirm">
          <p>确认解除「{remove.name}」的讲师分配？</p>
          <button className="button secondary" onClick={() => setRemove(undefined)}>
            取消
          </button>
          <button className="button primary" disabled={busy} onClick={() => void unassign()}>
            确认解除
          </button>
        </div>
      )}
      {teacher.status === 'ACTIVE' && (
        <LoadState {...request} retry={request.refresh}>
          <div className="admin-form instructor-assign-form">
            <label>
              分配新的班级
              <select
                value={classId || ''}
                onChange={(e) => setClassId(Number(e.target.value) || undefined)}
              >
                <option value="">请选择未分配的班级</option>
                {candidates.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} · {c.courseTitle}
                  </option>
                ))}
              </select>
            </label>
            <button
              className="button primary"
              disabled={!selected || busy}
              onClick={() => void assign()}
            >
              <Plus size={16} /> 分配班级
            </button>
            <p className="muted">系统会校验讲师已有课时，防止跨班授课时间冲突。</p>
          </div>
        </LoadState>
      )}
    </Modal>
  )
}
