import { HeadingWithHelp } from '../../../shared/HelpTip'
import { ArrowRight, Eye, EyeOff, LockKeyhole, User } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { message } from '../../../shared/api'
import { Logo } from '../../../shared/ui'
import { useAuth } from '../context/AuthContext'
import { LoginAside } from '../components/LoginAside'
export function Login({ admin = false, teacher = false }: { admin?: boolean; teacher?: boolean }) {
  const { login } = useAuth()
  const location = useLocation()
  const [username, setUsername] = useState(
      admin ? 'admin' : teacher ? 'teacher' : location.state?.username || 'student',
    ),
    [password, setPassword] = useState(
      admin ? 'Admin123!' : teacher ? 'Teacher123!' : location.state?.username ? '' : 'Xuetu123!',
    ),
    [show, setShow] = useState(false),
    [busy, setBusy] = useState(false),
    [error, setError] = useState('')
  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      await login(username, password)
    } catch (e) {
      setError(message(e))
    } finally {
      setBusy(false)
    }
  }
  return (
    <main className={admin || teacher ? 'login-page admin-login' : 'login-page'}>
      <LoginAside portal={admin ? 'admin' : teacher ? 'teacher' : 'student'} />
      <section className="login-form-wrap">
        <form className="login-form" onSubmit={submit}>
          <div className="mobile-logo">
            <Logo />
          </div>
          <HeadingWithHelp
            label="演示账号"
            help={
              admin
                ? '演示账号：admin / Admin123!'
                : teacher
                  ? '演示账号：teacher / Teacher123!'
                  : '演示账号：student / Xuetu123!'
            }
          >
            {admin ? '教务管理后台' : teacher ? '讲师工作台' : '学员登录'}
          </HeadingWithHelp>
          <label>
            {admin ? '管理员账号' : teacher ? '讲师账号' : '学员账号'}
            <div className="input-icon">
              <User size={18} />
              <input
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
                placeholder="请输入登录账号"
              />
            </div>
          </label>
          <label>
            登录密码
            <div className="input-icon">
              <LockKeyhole size={18} />
              <input
                type={show ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                placeholder="请输入密码"
              />
              <button
                type="button"
                className="icon-button"
                aria-label="显示密码"
                onClick={() => setShow(!show)}
              >
                {show ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </div>
          </label>
          {error && <p className="form-error">{error}</p>}
          <button className="button primary login-button" disabled={busy}>
            {busy
              ? '正在登录…'
              : admin
                ? '登录管理后台'
                : teacher
                  ? '登录讲师工作台'
                  : '登录学途无忧'}
            <ArrowRight size={18} />
          </button>

          {!admin && !teacher && (
            <Link to="/register" className="text-link login-switch">
              没有账号？注册学员
            </Link>
          )}
          <Link className="text-link login-switch" to={admin || teacher ? '/' : '/admin'}>
            {admin || teacher ? '返回学员登录' : '前往教务管理后台'}
            <ArrowRight size={15} />
          </Link>
          {!teacher && (
            <Link className="text-link login-switch" to="/teacher">
              前往讲师工作台
              <ArrowRight size={15} />
            </Link>
          )}
        </form>
      </section>
    </main>
  )
}
