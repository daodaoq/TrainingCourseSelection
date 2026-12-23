import {
  AlertTriangle,
  Bell,
  Route as RouteIcon,
  BookOpenCheck,
  CalendarDays,
  ChevronDown,
  ClipboardCheck,
  ClipboardList,
  Database,
  GraduationCap,
  HardDrive,
  Activity,
  Grid2X2,
  LayoutDashboard,
  LibraryBig,
  LifeBuoy,
  ListOrdered,
  LogOut,
  Menu,
  Settings,
  Sparkles,
  Star,
  TicketPercent,
  Wallet,
  X,
} from 'lucide-react'
import { useEffect, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../modules/auth/context/AuthContext'
import { api } from './api'
import { Logo } from './ui'
import { Avatar } from './Avatar'

const primaryNav = [
  { to: '/', label: '学习首页', icon: LayoutDashboard },
  { to: '/courses', label: '课程中心', icon: LibraryBig },
  { to: '/classes', label: '开班计划', icon: CalendarDays },
  { to: '/orders', label: '我的报名', icon: ClipboardList },
  { to: '/teaching', label: '教学中心', icon: BookOpenCheck },
]
const secondaryNav = [
  { to: '/assessment', label: '考试中心', icon: ClipboardCheck },
  { to: '/waitlist', label: '候补中心', icon: ListOrdered },
  { to: '/learning', label: '学习档案', icon: GraduationCap },
  { to: '/study-plan', label: 'AI 学习规划', icon: RouteIcon },
  { to: '/warnings', label: '学习预警', icon: AlertTriangle },
  { to: '/evaluations', label: '我的课程评价', icon: Star },
  { to: '/coupons', label: '优惠券中心', icon: TicketPercent },
  { to: '/finance', label: '账单与发票', icon: Wallet },
  { to: '/support', label: '学员服务', icon: LifeBuoy },
  { to: '/knowledge', label: 'RAG 知识库', icon: Database },
  { to: '/resources', label: '课程资源', icon: BookOpenCheck },
  { to: '/files', label: '学习资料库', icon: HardDrive },
  { to: '/order-events', label: '报名动态', icon: Activity },
  { to: '/account', label: '个人设置', icon: Settings },
]
type NavItem = (typeof primaryNav)[number]

export function Layout() {
  const { user, logout } = useAuth()
  const [mobile, setMobile] = useState(false),
    [account, setAccount] = useState(false),
    [more, setMore] = useState(false),
    [unread, setUnread] = useState(0)
  const navigate = useNavigate(),
    location = useLocation()
  useEffect(() => {
    window.scrollTo(0, 0)
    setMobile(false)
    setMore(false)
    setAccount(false)
  }, [location.pathname])
  useEffect(() => {
    const refresh = () =>
      api<{ count: number }>('/support/notifications/unread')
        .then((x) => setUnread(x.count))
        .catch(() => {})
    void refresh()
    window.addEventListener('xuetu-notification-change', refresh)
    const refreshVisible = () => {
      if (!document.hidden) void refresh()
    }
    const timer = setInterval(refreshVisible, 30000)
    document.addEventListener('visibilitychange', refreshVisible)
    return () => {
      document.removeEventListener('visibilitychange', refreshVisible)
      window.removeEventListener('xuetu-notification-change', refresh)
      clearInterval(timer)
    }
  }, [location.pathname])
  const render = (n: NavItem) => (
    <NavLink
      to={n.to}
      end={n.to === '/'}
      key={n.to}
      onClick={() => {
        setMobile(false)
        setMore(false)
      }}
      className={({ isActive }) => (isActive ? 'active' : '')}
    >
      <n.icon size={17} />
      {n.label}
    </NavLink>
  )
  const moreActive = secondaryNav.some((n) => location.pathname.startsWith(n.to))
  return (
    <div className="student-shell">
      <header className="student-header">
        <div className="student-header-inner">
          <button className="brand-button" onClick={() => navigate('/')}>
            <Logo />
          </button>
          <nav className={'student-nav ' + (mobile ? 'visible' : '')}>
            {primaryNav.map(render)}
            <div className="more-navigation">
              <button
                className={'more-nav-button ' + (moreActive ? 'active' : '')}
                onClick={() => setMore(!more)}
              >
                <Grid2X2 size={17} /> 更多服务 <ChevronDown size={14} />
              </button>
              {more && <div className="more-menu">{secondaryNav.map(render)}</div>}
            </div>
            <div className="mobile-secondary-nav">{secondaryNav.map(render)}</div>
            <NavLink to="/assistant" className="mobile-assistant" onClick={() => setMobile(false)}>
              <Sparkles size={17} /> AI 报名助手
            </NavLink>
          </nav>
          <div className="student-header-right">
            <button
              className="notification-bell icon-button"
              aria-label="站内通知"
              title="站内通知"
              onClick={() => navigate('/support?tab=notifications')}
            >
              <Bell size={20} />
              {unread > 0 && <span>{unread > 99 ? '99+' : unread}</span>}
            </button>
            <button className="top-ai" onClick={() => navigate('/assistant')}>
              <Sparkles size={17} />
              <span>AI 助手</span>
            </button>
            <div className="account-wrap">
              <button className="account-button" onClick={() => setAccount(!account)}>
                <Avatar user={user} />
                <span className="account-name">
                  <strong>{user?.displayName}</strong>
                  <small>学习学员</small>
                </span>
                <ChevronDown size={14} />
              </button>
              {account && (
                <div className="account-menu">
                  <strong>{user?.displayName}</strong>
                  <small>{user?.email}</small>
                  <button
                    onClick={() => {
                      setAccount(false)
                      navigate('/account')
                    }}
                  >
                    <Settings size={17} /> 个人设置
                  </button>
                  <button
                    onClick={() => {
                      setAccount(false)
                      void logout()
                    }}
                  >
                    <LogOut size={17} /> 退出登录
                  </button>
                </div>
              )}
            </div>
            <button
              className="icon-button mobile-menu"
              onClick={() => setMobile(!mobile)}
              aria-label="菜单"
            >
              {mobile ? <X /> : <Menu />}
            </button>
          </div>
        </div>
      </header>
      <main className="student-content">
        <Outlet />
      </main>
      <button
        className="student-float-ai"
        onClick={() => navigate('/assistant')}
        aria-label="咨询 AI 助手"
      >
        <Sparkles size={23} />
        <span>AI 助手</span>
      </button>
    </div>
  )
}
