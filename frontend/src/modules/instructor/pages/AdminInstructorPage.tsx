import { CalendarDays, Pencil, Plus, Search, ShieldCheck, ShieldOff } from 'lucide-react'
import { useState } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { Modal, LoadState, PageHeader, useToast } from '../../../shared/ui'
import { message } from '../../../shared/api'
import { useRequest } from '../../../shared/useRequest'
import { instructorApi } from '../api'
import { ClassAssignment } from '../components/ClassAssignment'
import { InstructorEditor } from '../components/InstructorEditor'
import type { InstructorProfile } from '../types'

export function AdminInstructorPage() {
  const request = useRequest(instructorApi.list)
  const [keyword, setKeyword] = useState('')
  const [editor, setEditor] = useState<{ teacher?: InstructorProfile }>()
  const [assignedId, setAssignedId] = useState<number>()
  const [statusTarget, setStatusTarget] = useState<InstructorProfile>()
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  const instructors = request.data || []
  const assigned = instructors.find((t) => t.id === assignedId)
  const rows = instructors.filter((t) =>
    (t.displayName + t.username + t.specialty + t.email + t.phone)
      .toLowerCase()
      .includes(keyword.toLowerCase()),
  )
  async function changeStatus() {
    if (!statusTarget) return
    setBusy(true)
    try {
      await instructorApi.setActive(statusTarget.id, statusTarget.status !== 'ACTIVE')
      toast('讲师状态已更新')
      setStatusTarget(undefined)
      request.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader
        title="讲师管理"
        description="维护讲师资料与登录账号，分配授课班级，并校验跨班课时冲突。"
        action={
          <button className="button primary" onClick={() => setEditor({})}>
            <Plus size={18} /> 新增讲师
          </button>
        }
      />
      <div className="filter-panel inline-filter">
        <div className="search-input">
          <Search size={18} />
          <input
            placeholder="搜索讲师姓名、账号、专长…"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
          />
        </div>
        <span className="muted">共 {rows.length} 位讲师</span>
      </div>
      <LoadState {...request} retry={request.refresh}>
        <AdminTable
          headers={['讲师', '专长', '联系方式', '授课班级', '状态', '操作']}
          count={rows.length}
        >
          {rows.map((t) => (
            <tr key={t.id}>
              <td>
                <div className="table-course">
                  <span className="avatar">{t.displayName[0]}</span>
                  <div>
                    <strong>{t.displayName}</strong>
                    <small>{t.username}</small>
                  </div>
                </div>
              </td>
              <td>{t.specialty}</td>
              <td>
                {t.phone}
                <small>{t.email}</small>
              </td>
              <td>
                {t.classes.length} 个班级
                <small>{t.classes.map((c) => c.name).join('、') || '尚未分配'}</small>
              </td>
              <td>
                <span className={'badge ' + (t.status === 'ACTIVE' ? 'open' : 'ended')}>
                  <span className="badge-dot" />
                  {t.status === 'ACTIVE' ? '启用' : '停用'}
                </span>
              </td>
              <td>
                <div className="instructor-actions">
                  <button className="button secondary" onClick={() => setEditor({ teacher: t })}>
                    <Pencil size={14} /> 编辑
                  </button>
                  <button className="button secondary" onClick={() => setAssignedId(t.id)}>
                    <CalendarDays size={14} /> 班级分配
                  </button>
                  <button className="button secondary" onClick={() => setStatusTarget(t)}>
                    {t.status === 'ACTIVE' ? <ShieldOff size={14} /> : <ShieldCheck size={14} />}{' '}
                    {t.status === 'ACTIVE' ? '停用' : '启用'}
                  </button>
                </div>
              </td>
            </tr>
          ))}
        </AdminTable>
      </LoadState>
      {editor && (
        <InstructorEditor
          teacher={editor.teacher}
          onClose={() => setEditor(undefined)}
          onSaved={() => {
            setEditor(undefined)
            request.refresh()
          }}
        />
      )}
      {assigned && (
        <ClassAssignment
          teacher={assigned}
          instructors={instructors}
          onClose={() => setAssignedId(undefined)}
          onChanged={request.refresh}
        />
      )}
      {statusTarget && (
        <Modal
          title={statusTarget.status === 'ACTIVE' ? '停用讲师' : '启用讲师'}
          onClose={() => setStatusTarget(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setStatusTarget(undefined)}>
                取消
              </button>
              <button
                className="button primary"
                disabled={busy}
                onClick={() => void changeStatus()}
              >
                确认
              </button>
            </>
          }
        >
          <p>
            确认{statusTarget.status === 'ACTIVE' ? '停用' : '启用'}讲师「{statusTarget.displayName}
            」的账号？
          </p>
          {statusTarget.status === 'ACTIVE' && (
            <p className="muted">该讲师将无法登录或继续管理授课班级。</p>
          )}
        </Modal>
      )}
    </>
  )
}
