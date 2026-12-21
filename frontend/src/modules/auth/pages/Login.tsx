import {
  ArrowRight,
  BookOpen,
  CalendarDays,
  Eye,
  EyeOff,
  LockKeyhole,
  Sparkles,
  User,
} from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { message } from '../../../shared/api'
import { Logo } from '../../../shared/ui'
import { useAuth } from '../context/AuthContext'
import { LearningBookIllustration } from '../../../shared/illustrations/LearningBookIllustration'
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
      <section className="login-aside">
        <Logo />
        <div className="login-story">
          <div className="login-kicker">
            <Sparkles size={16} />{' '}
            {admin
              ? '学途无忧 · 教务管理系统'
              : teacher
                ? '学途无忧 · 讲师工作台'
                : '让每一步学习都更容易'}
          </div>
          <h1>
            {admin ? (
              <>
                让培训运营
                <br />
                <span>井井有条。</span>
              </>
            ) : teacher ? (
              <>
                让每一次授课
                <br />
                <span>清晰有序。</span>
              </>
            ) : (
              <>
                从今天开始，
                <br />
                找到属于你的<span>学习方向。</span>
              </>
            )}
          </h1>
          <p>
            {admin
              ? '课程、班级、报名订单、学习档案和知识库统一管理，支持教务团队协作。'
              : teacher
                ? '管理本人授课班级、教学计划、作业批改和学员考核成绩。'
                : '一站式职业技能培训服务，从课程探索到学习成长，陪伴你每一次进阶。'}
          </p>
          <div className="login-points">
            <div>
              <BookOpen /> {admin ? '课程配置' : teacher ? '教学计划' : '精选课程体系'}
            </div>
            <div>
              <CalendarDays /> {admin ? '班级管理' : teacher ? '授课班级' : '实时开班计划'}
            </div>
            <div>
              <Sparkles /> {admin ? '智能知识服务' : teacher ? '学习反馈' : 'AI 专属学习顾问'}
            </div>
          </div>
        </div>
        {!admin && !teacher && (
          <div className="login-line-art">
            <LearningBookIllustration />
          </div>
        )}
        <div className="login-credit">学途无忧 · 职业培训与终身学习</div>
      </section>
      <section className="login-form-wrap">
        <form className="login-form" onSubmit={submit}>
          <div className="mobile-logo">
            <Logo />
          </div>
          <span className="eyebrow">WELCOME BACK</span>
          <h2>{admin ? '教务管理后台' : teacher ? '讲师工作台' : '欢迎回来'}</h2>
          <p>
            {admin
              ? '使用管理员账号进入教务管理工作台。'
              : teacher
                ? '使用讲师账号进入授课工作台。'
                : '登录你的学员账号，开启学习之旅。'}
          </p>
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
          <div className="demo-tip">
            <Sparkles size={17} />
            <div>
              <strong>实训演示账号</strong>
              <p>
                {admin
                  ? 'admin / Admin123!'
                  : teacher
                    ? 'teacher / Teacher123!'
                    : 'student / Xuetu123!'}
                （已为你填写）
              </p>
            </div>
          </div>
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
