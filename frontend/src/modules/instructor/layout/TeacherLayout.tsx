import {
  AlertTriangle,
  BookOpenCheck,
  ChevronDown,
  GraduationCap,
  LogOut,
  Menu,
  UserRound,
  X,
  FolderOpen,
  Sparkles,
} from 'lucide-react'
import { useState } from 'react'
import { NavLink, Outlet, Link } from 'react-router-dom'
import { useAuth } from '../../auth/context/AuthContext'
import { Logo } from '../../../shared/ui'
import { Avatar } from '../../../shared/Avatar'

export function TeacherLayout() {
  const { user, logout } = useAuth()
  const [mobile, setMobile] = useState(false)
  const [accountMenu, setAccountMenu] = useState(false)
  return (
    <div className="teacher-shell">
      <header className="teacher-topbar">
        <div className="teacher-navbar">
          <Link to="/teacher" className="teacher-brand" onClick={() => setMobile(false)}>
            <Logo />
          </Link>
          <span className="teacher-role">
            <GraduationCap size={16} /> 讲师工作台
          </span>
          <button
            className="icon-button mobile-only"
            aria-label="打开菜单"
            onClick={() => setMobile(!mobile)}
          >
            {mobile ? <X /> : <Menu />}
          </button>
          <nav className={'teacher-nav ' + (mobile ? 'visible' : '')}>
            <NavLink to="/teacher" end onClick={() => setMobile(false)}>
              <BookOpenCheck size={18} /> 我的授课
            </NavLink>
            <NavLink to="/teacher/resources" onClick={() => setMobile(false)}>
              <FolderOpen size={18} /> 课程资源
            </NavLink>
            <NavLink to="/teacher/warnings" onClick={() => setMobile(false)}>
              <AlertTriangle size={18} /> 学习预警
            </NavLink>
            <NavLink to="/teacher/assistant" onClick={() => setMobile(false)}>
              <Sparkles size={18} /> AI 教学助手
            </NavLink>
            <NavLink to="/teacher/account" onClick={() => setMobile(false)}>
              <UserRound size={18} /> 账号安全
            </NavLink>
          </nav>
          <div className="teacher-account">
            <button
              className="teacher-account-button"
              aria-expanded={accountMenu}
              onClick={() => setAccountMenu(!accountMenu)}
            >
              <Avatar user={user} />
              <strong>{user?.displayName}</strong>
              <ChevronDown size={15} />
            </button>
            {accountMenu && (
              <div className="teacher-account-menu">
                <Link to="/teacher/account" onClick={() => setAccountMenu(false)}>
                  <UserRound size={16} /> 账号安全
                </Link>
                <button onClick={() => void logout()}>
                  <LogOut size={16} /> 退出登录
                </button>
              </div>
            )}
          </div>
        </div>
      </header>
      <main className="teacher-content">
        <Outlet />
      </main>
    </div>
  )
}
