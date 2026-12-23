import { HeadingWithHelp } from '../../../shared/HelpTip'
import { LockKeyhole, ShieldCheck, UserRound } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { useAuth } from '../context/AuthContext'
import { AvatarEditor } from '../components/AvatarEditor'
import { message, post } from '../../../shared/api'
import { PageHeader, useToast } from '../../../shared/ui'

export function RoleAccountPage({
  roleLabel,
  description,
}: {
  roleLabel: string
  description?: string
}) {
  const { user, logout } = useAuth()
  const toast = useToast()
  const [currentPassword, setCurrent] = useState('')
  const [newPassword, setNext] = useState('')
  const [repeat, setRepeat] = useState('')
  const [busy, setBusy] = useState(false)

  async function change(e: FormEvent) {
    e.preventDefault()
    if (newPassword !== repeat) {
      toast('两次密码不一致', 'error')
      return
    }
    setBusy(true)
    try {
      await post('/account/password', { currentPassword, newPassword })
      toast('密码更新成功，请重新登录')
      await logout()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader title="账号安全" description={description} />
      <div className="account-grid">
        <section className="panel account-profile-panel">
          <AvatarEditor />
          <h2>{user?.displayName}</h2>
          <p>@{user?.username}</p>
          <div className="key-values">
            <div>
              <span>角色</span>
              <b>{roleLabel}</b>
            </div>
            <div>
              <span>电话</span>
              <b>{user?.phone}</b>
            </div>
            <div>
              <span>邮箱</span>
              <b>{user?.email}</b>
            </div>
          </div>
          <span className="teacher-role">
            <ShieldCheck size={16} /> {roleLabel}
          </span>
        </section>
        <section className="panel">
          <div className="panel-heading">
            <div>
              <HeadingWithHelp help="修改密码后需要重新登录。" label="密码修改说明">
                <LockKeyhole size={18} /> 修改密码
              </HeadingWithHelp>
            </div>
            <UserRound size={20} />
          </div>
          <form className="admin-form account-form" onSubmit={change}>
            <label>
              当前密码
              <input
                type="password"
                autoComplete="current-password"
                required
                value={currentPassword}
                onChange={(e) => setCurrent(e.target.value)}
              />
            </label>
            <label>
              新密码
              <input
                type="password"
                autoComplete="new-password"
                required
                minLength={8}
                maxLength={100}
                value={newPassword}
                onChange={(e) => setNext(e.target.value)}
              />
            </label>
            <label>
              确认新密码
              <input
                type="password"
                autoComplete="new-password"
                required
                value={repeat}
                onChange={(e) => setRepeat(e.target.value)}
              />
            </label>
            <button className="button primary" disabled={busy}>
              更新密码
            </button>
          </form>
        </section>
      </div>
    </>
  )
}
