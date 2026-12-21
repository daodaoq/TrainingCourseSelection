import { ArrowLeft, GraduationCap, UserPlus } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { message, post } from '../../../shared/api'
import { Logo, useToast } from '../../../shared/ui'

export function RegisterPage() {
  const [form, setForm] = useState({
      username: '',
      displayName: '',
      password: '',
      confirm: '',
      phone: '',
      email: '',
    }),
    [busy, setBusy] = useState(false),
    [error, setError] = useState('')
  const toast = useToast(),
    navigate = useNavigate()
  function field(key: keyof typeof form, value: string) {
    setForm((f) => ({ ...f, [key]: value }))
  }
  async function submit(e: FormEvent) {
    e.preventDefault()
    setError('')
    if (form.password !== form.confirm) {
      setError('两次密码不一致')
      return
    }
    setBusy(true)
    try {
      const { confirm, ...body } = form
      await post('/auth/register', body)
      toast('注册成功，请使用新账号登录')
      navigate('/', { replace: true, state: { username: form.username } })
    } catch (e) {
      setError(message(e))
    } finally {
      setBusy(false)
    }
  }
  return (
    <main className="register-page">
      <div className="register-shell">
        <Link to="/" className="brand-button">
          <Logo />
        </Link>
        <form className="panel register-form" onSubmit={submit}>
          <div className="register-icon">
            <GraduationCap size={30} />
          </div>
          <h1>开启你的职业学习之旅</h1>
          <p>创建学员账号，即可探索培训课程和智能服务。</p>
          <div className="form-two">
            <label className="field-label">
              登录账号
              <input
                required
                minLength={3}
                maxLength={40}
                pattern="[a-zA-Z0-9_]{3,40}"
                value={form.username}
                onChange={(e) => field('username', e.target.value)}
                placeholder="字母、数字、下划线"
              />
            </label>
            <label className="field-label">
              学员姓名
              <input
                required
                maxLength={60}
                value={form.displayName}
                onChange={(e) => field('displayName', e.target.value)}
                placeholder="请输入姓名"
              />
            </label>
          </div>
          <div className="form-two">
            <label className="field-label">
              手机号
              <input
                required
                type="tel"
                value={form.phone}
                onChange={(e) => field('phone', e.target.value)}
                placeholder="联系电话"
              />
            </label>
            <label className="field-label">
              邮箱
              <input
                required
                type="email"
                value={form.email}
                onChange={(e) => field('email', e.target.value)}
                placeholder="电子邮箱"
              />
            </label>
          </div>
          <label className="field-label">
            设置密码
            <input
              required
              type="password"
              minLength={8}
              maxLength={100}
              value={form.password}
              onChange={(e) => field('password', e.target.value)}
              placeholder="至少 8 位字符"
            />
          </label>
          <label className="field-label">
            确认密码
            <input
              required
              type="password"
              value={form.confirm}
              onChange={(e) => field('confirm', e.target.value)}
              placeholder="再次输入密码"
            />
          </label>
          {error && <p className="form-error">{error}</p>}
          <button className="button primary" disabled={busy}>
            <UserPlus size={17} /> {busy ? '注册中…' : '创建学员账号'}
          </button>
          <Link className="text-link register-back" to="/">
            <ArrowLeft size={15} /> 已有账号？返回登录
          </Link>
        </form>
      </div>
    </main>
  )
}
