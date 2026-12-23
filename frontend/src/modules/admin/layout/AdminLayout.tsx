import {
  AlertTriangle,
  ArrowLeftRight,
  BookOpenCheck,
  CalendarDays,
  ChartNoAxesCombined,
  ClipboardCheck,
  ClipboardList,
  Database,
  FileQuestion,
  GraduationCap,
  HardDrive,
  Activity,
  Server,
  LayoutDashboard,
  LibraryBig,
  ListOrdered,
  LogOut,
  Menu,
  MessagesSquare,
  Star,
  ScrollText,
  ShieldCheck,
  Sparkles,
  TicketPercent,
  Users,
  UserRound,
  Wallet,
  X,
} from 'lucide-react'
import { useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { Logo } from '../../../shared/ui'
import { Avatar } from '../../../shared/Avatar'
import { useAuth } from '../../auth/context/AuthContext'

const groups = [
  {
    label: '工作台',
    items: [
      { path: '', label: '教务概览', icon: LayoutDashboard },
      { path: 'analytics', label: '运营数据分析', icon: ChartNoAxesCombined },
    ],
  },
  {
    label: '培训业务',
    items: [
      { path: 'courses', label: '课程管理', icon: LibraryBig },
      { path: 'classes', label: '班级管理', icon: CalendarDays },
      { path: 'orders', label: '报名订单', icon: ClipboardList },
      { path: 'order-changes', label: '转班退费审批', icon: ArrowLeftRight },
      { path: 'order-events', label: '订单轨迹检索', icon: Activity },
      { path: 'waitlist', label: '候补队列', icon: ListOrdered },
    ],
  },
  {
    label: '教学考核',
    items: [
      { path: 'instructors', label: '讲师管理', icon: Users },
      { path: 'learning', label: '学习档案', icon: GraduationCap },
      { path: 'warnings', label: '学习预警', icon: AlertTriangle },
      { path: 'teaching', label: '教学与作业', icon: BookOpenCheck },
      { path: 'resources', label: '课程资源', icon: HardDrive },
      { path: 'questions', label: '考试题库', icon: FileQuestion },
      { path: 'papers', label: '试卷管理', icon: ClipboardCheck },
      { path: 'evaluations', label: '课程评价审核', icon: Star },
    ],
  },
  {
    label: '运营服务',
    items: [
      { path: 'campaigns', label: '优惠活动', icon: TicketPercent },
      { path: 'finance', label: '财务与发票', icon: Wallet },
      { path: 'tickets', label: '咨询工单', icon: MessagesSquare },
    ],
  },
  {
    label: '智能服务',
    items: [
      { path: 'assistant', label: 'AI 教务助手', icon: Sparkles },
      { path: 'knowledge', label: '官方知识库', icon: Database },
      { path: 'files', label: '官方文件管理', icon: HardDrive },
      { path: 'ai', label: 'AI 运行分析', icon: ChartNoAxesCombined },
    ],
  },
  {
    label: '系统管理',
    items: [
      { path: 'students', label: '学员账号', icon: Users },
      { path: 'audit', label: '操作审计', icon: ScrollText },
      { path: 'middleware', label: '中间件运行中心', icon: Server },
      { path: 'account', label: '个人设置', icon: UserRound },
    ],
  },
]
export function AdminLayout() {
  const { user, logout } = useAuth(),
    location = useLocation(),
    [mobile, setMobile] = useState(false)
  const current =
    groups
      .flatMap((g) => g.items)
      .find((n) =>
        n.path
          ? location.pathname === '/admin/' + n.path
          : location.pathname.replace(/\/$/, '') === '/admin',
      )?.label || '教务概览'
  return (
    <div className="app-shell admin-shell">
      {mobile && <div className="mobile-overlay" onClick={() => setMobile(false)} />}
      <aside className={'sidebar admin-sidebar ' + (mobile ? 'visible' : '')}>
        <div className="sidebar-brand">
          <Logo />
          <button
            className="icon-button mobile-only"
            aria-label="关闭菜单"
            onClick={() => setMobile(false)}
          >
            <X />
          </button>
        </div>
        <div className="admin-role">
          <ShieldCheck size={15} /> 教务管理后台
        </div>
        <nav className="sidebar-nav grouped-nav">
          {groups.map((group) => (
            <div key={group.label} className="nav-group">
              <div className="nav-caption">{group.label}</div>
              {group.items.map((n) => (
                <NavLink
                  to={'/admin' + (n.path ? '/' + n.path : '')}
                  end={!n.path}
                  key={n.path}
                  onClick={() => setMobile(false)}
                  className={({ isActive }) => 'nav-item ' + (isActive ? 'selected' : '')}
                >
                  <n.icon size={18} />
                  <span>{n.label}</span>
                </NavLink>
              ))}
            </div>
          ))}
        </nav>
        <div className="sidebar-bottom compact-sidebar-bottom">
          <button className="button secondary admin-logout" onClick={() => void logout()}>
            <LogOut size={17} /> 退出管理后台
          </button>
        </div>
      </aside>
      <div className="main-shell">
        <header className="topbar">
          <div className="topbar-left">
            <button
              className="icon-button mobile-only"
              aria-label="菜单"
              onClick={() => setMobile(true)}
            >
              <Menu />
            </button>
            <span className="breadcrumb-root">教务管理后台</span>
            <span className="breadcrumb-divider">/</span>
            <strong>{current}</strong>
          </div>
          <div className="topbar-right">
            <span className="admin-role">
              <ShieldCheck size={15} /> 管理员
            </span>
            <NavLink to="/admin/account" className="admin-account-link" aria-label="个人设置">
              <Avatar user={user} />
              <strong className="admin-name">{user?.displayName}</strong>
            </NavLink>
          </div>
        </header>
        <main className="page-container">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
