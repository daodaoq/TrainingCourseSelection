import {
  AlertCircle,
  ArrowUpRight,
  BookOpen,
  Calculator,
  ChartNoAxesCombined,
  CheckCircle2,
  Cloud,
  Code2,
  Inbox,
  Languages,
  LoaderCircle,
  Palette,
  Sparkles,
  Video,
  X,
} from 'lucide-react'
import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { money } from './api'
import type { Course } from './types'
import { HeadingWithHelp, HelpTip } from './HelpTip'
export { HelpTip, HeadingWithHelp } from './HelpTip'
const icons: Record<string, typeof BookOpen> = {
  code: Code2,
  chart: ChartNoAxesCombined,
  sparkles: Sparkles,
  video: Video,
  palette: Palette,
  calculator: Calculator,
  cloud: Cloud,
  languages: Languages,
}
export function CourseIcon({
  icon,
  color,
  size = 'normal',
}: {
  icon: string
  color: string
  size?: 'normal' | 'small' | 'large'
}) {
  const Icon = icons[icon] || BookOpen
  return (
    <span className={'course-icon ' + color + ' ' + size}>
      <Icon size={size === 'large' ? 30 : size === 'small' ? 19 : 24} strokeWidth={1.8} />
    </span>
  )
}
export function Logo() {
  return (
    <div className="logo">
      <img className="logo-mark" src="/logo.svg?v=2" alt="" width={42} height={42} />
      <div>
        <strong>
          学途无忧<span>.</span>
        </strong>
      </div>
    </div>
  )
}
export function PageHeader({
  title,
  description,
  meta,
  action,
}: {
  title: string
  description?: ReactNode
  meta?: ReactNode
  action?: ReactNode
}) {
  return (
    <div className="page-heading">
      <div>
        <HeadingWithHelp as="h1" help={description} label={title + '说明'}>
          {title}
        </HeadingWithHelp>
        {meta && <p>{meta}</p>}
      </div>
      {action}
    </div>
  )
}
export const statusLabels: Record<string, string> = {
  OPEN: '报名中',
  FULL: '已满班',
  STARTED: '已开班',
  ENDED: '已结束',
  PENDING: '待缴费',
  PAID: '已缴费',
  CANCELLED: '已取消',
  REFUNDED: '已退费',
  ACTIVE: '学习中',
  COMPLETED: '已完成',
  CLOSED: '已关闭',
  WAITING: '排队中',
  OFFERED: '待领取',
  FULFILLED: '已领取',
  EXPIRED: '已过期',
  GRADED: '已批改',
  SUBMITTED: '待批改',
}
export function Badge({ status }: { status: string }) {
  return (
    <span className={'badge ' + status.toLowerCase()}>
      <span className="badge-dot" />
      {statusLabels[status] || status}
    </span>
  )
}
export function Empty({ title = '暂无数据', detail }: { title?: string; detail?: string }) {
  return (
    <div className="empty">
      <Inbox size={36} strokeWidth={1.4} />
      <div className="inline-help">
        <strong>{title}</strong>
        {detail && <HelpTip label={title + '说明'}>{detail}</HelpTip>}
      </div>
    </div>
  )
}
export function LoadState({
  loading,
  error,
  children,
  retry,
}: {
  loading: boolean
  error: string
  children: ReactNode
  retry?: () => void
}) {
  if (loading)
    return (
      <div className="empty">
        <LoaderCircle className="spin" size={30} />
        <span>正在加载...</span>
      </div>
    )
  if (error)
    return (
      <div className="empty error">
        <AlertCircle size={26} />
        <strong>{error}</strong>
        {retry && (
          <button className="button secondary" onClick={retry}>
            重试
          </button>
        )}
      </div>
    )
  return <>{children}</>
}
export function Modal({
  title,
  help,
  children,
  onClose,
  footer,
}: {
  title: string
  help?: ReactNode
  children: ReactNode
  onClose: () => void
  footer?: ReactNode
}) {
  useEffect(() => {
    const key = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', key)
    return () => window.removeEventListener('keydown', key)
  }, [onClose])
  return (
    <div
      className="modal-backdrop"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose()
      }}
    >
      <section className="modal" role="dialog" aria-modal="true" aria-label={title}>
        <header>
          <HeadingWithHelp help={help} label={title + '说明'}>
            {title}
          </HeadingWithHelp>
          <button className="icon-button" aria-label="关闭" onClick={onClose}>
            <X size={20} />
          </button>
        </header>
        <div className="modal-content">{children}</div>
        {footer && <footer>{footer}</footer>}
      </section>
    </div>
  )
}
const ToastContext = createContext<(text: string, type?: 'success' | 'error') => void>(() => {})
export const useToast = () => useContext(ToastContext)
export function ToastProvider({ children }: { children: ReactNode }) {
  const [toast, setToast] = useState<{ text: string; type: 'success' | 'error' }>()
  useEffect(() => {
    if (!toast) return
    const t = setTimeout(() => setToast(undefined), 3500)
    return () => clearTimeout(t)
  }, [toast])
  return (
    <ToastContext.Provider value={(text, type = 'success') => setToast({ text, type })}>
      {children}
      {toast && (
        <div role="status" className={'toast ' + toast.type}>
          {toast.type === 'success' ? <CheckCircle2 size={18} /> : <AlertCircle size={18} />}
          <span>{toast.text}</span>
          <button className="icon-button" aria-label="关闭通知" onClick={() => setToast(undefined)}>
            <X size={16} />
          </button>
        </div>
      )}
    </ToastContext.Provider>
  )
}
export function CourseCard({ course }: { course: Course }) {
  return (
    <Link to={'/courses/' + course.id} className="course-card">
      <div className="course-card-top">
        <CourseIcon icon={course.icon} color={course.color} />
        <span className="tag">{course.level}</span>
      </div>
      <div>
        <div className="eyebrow">{course.category}</div>
        <h3>{course.title}</h3>
        <p>{course.summary}</p>
      </div>
      <div className="course-card-bottom">
        <div>
          <strong>{money(course.price)}</strong>
          <small> / {course.hours} 学时</small>
        </div>
        <span className="round-arrow">
          <ArrowUpRight size={17} />
        </span>
      </div>
    </Link>
  )
}
