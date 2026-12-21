import { LockKeyhole, ShieldCheck, UserRound } from 'lucide-react'
import { useEffect, useState, type FormEvent } from 'react'
import { api, dateTime, message, post, put } from '../../../shared/api'
import type { Profile } from '../../../shared/types'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { useAuth } from '../context/AuthContext'

interface AccountProfile {
  user: Profile
  bio: string
  learningGoal: string
  lastLoginAt?: string
  createdAt?: string
}
export function AccountPage() {
  const r = useRequest(() => api<AccountProfile>('/account/profile')),
    toast = useToast(),
    { refresh, logout } = useAuth()
  const [name, setName] = useState(''),
    [phone, setPhone] = useState(''),
    [email, setEmail] = useState(''),
    [bio, setBio] = useState(''),
    [goal, setGoal] = useState(''),
    [busy, setBusy] = useState(false),
    [password, setPassword] = useState(false),
    [current, setCurrent] = useState(''),
    [next, setNext] = useState(''),
    [repeat, setRepeat] = useState('')
  useEffect(() => {
    if (r.data) {
      setName(r.data.user.displayName)
      setPhone(r.data.user.phone)
      setEmail(r.data.user.email)
      setBio(r.data.bio || '')
      setGoal(r.data.learningGoal || '')
    }
  }, [r.data])
  async function save(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    try {
      await put('/account/profile', { displayName: name, phone, email, bio, learningGoal: goal })
      await refresh()
      r.refresh()
      toast('个人资料已更新')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function change() {
    if (next !== repeat) {
      toast('两次密码不一致', 'error')
      return
    }
    setBusy(true)
    try {
      await post('/account/password', { currentPassword: current, newPassword: next })
      toast('密码已更新，请重新登录')
      setPassword(false)
      await logout()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader title="个人设置" description="管理个人资料、学习目标和账号安全。" />
      <LoadState {...r} retry={r.refresh}>
        <div className="account-grid">
          <section className="panel account-profile-panel">
            <span className="avatar account-big-avatar">{r.data?.user.displayName[0]}</span>
            <h2>{r.data?.user.displayName}</h2>
            <p>@{r.data?.user.username}</p>
            <span className="badge open">
              <span className="badge-dot" />{' '}
              {r.data?.user.role === 'ADMIN' ? '教务管理员' : '培训学员'}
            </span>
            <div className="key-values">
              <div>
                <span>注册时间</span>
                <b>{r.data?.createdAt ? dateTime(r.data.createdAt) : '—'}</b>
              </div>
              <div>
                <span>最近登录</span>
                <b>{r.data?.lastLoginAt ? dateTime(r.data.lastLoginAt) : '—'}</b>
              </div>
            </div>
            <button className="button secondary" onClick={() => setPassword(true)}>
              <LockKeyhole size={17} /> 修改密码
            </button>
          </section>
          <section className="panel">
            <div className="panel-heading">
              <div>
                <h2>个人资料</h2>
                <p>完善学习目标，获得更适合的服务。</p>
              </div>
              <UserRound size={21} />
            </div>
            <form className="admin-form account-form" onSubmit={save}>
              <label>
                学员姓名
                <input required value={name} onChange={(e) => setName(e.target.value)} />
              </label>
              <div className="form-two">
                <label>
                  联系电话
                  <input required value={phone} onChange={(e) => setPhone(e.target.value)} />
                </label>
                <label>
                  电子邮箱
                  <input
                    required
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                  />
                </label>
              </div>
              <label>
                自我介绍
                <textarea
                  rows={4}
                  value={bio}
                  onChange={(e) => setBio(e.target.value)}
                  maxLength={500}
                />
              </label>
              <label>
                学习目标
                <textarea
                  rows={3}
                  value={goal}
                  onChange={(e) => setGoal(e.target.value)}
                  maxLength={300}
                />
              </label>
              <button className="button primary" disabled={busy}>
                保存资料
              </button>
            </form>
          </section>
        </div>
      </LoadState>
      {password && (
        <Modal
          title="修改账户密码"
          onClose={() => setPassword(false)}
          footer={
            <>
              <button className="button secondary" onClick={() => setPassword(false)}>
                取消
              </button>
              <button
                className="button primary"
                disabled={busy || !current || next.length < 8 || !repeat}
                onClick={change}
              >
                修改密码
              </button>
            </>
          }
        >
          <label className="field-label">
            当前密码
            <input type="password" value={current} onChange={(e) => setCurrent(e.target.value)} />
          </label>
          <label className="field-label">
            新密码
            <input type="password" value={next} onChange={(e) => setNext(e.target.value)} />
          </label>
          <label className="field-label">
            再次输入
            <input type="password" value={repeat} onChange={(e) => setRepeat(e.target.value)} />
          </label>
          <div className="notice">
            <ShieldCheck size={18} /> 修改后所有旧登录会话都会失效，请重新登录。
          </div>
        </Modal>
      )}
    </>
  )
}
