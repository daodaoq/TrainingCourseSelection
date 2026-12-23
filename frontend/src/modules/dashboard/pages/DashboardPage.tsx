import {
  ArrowRight,
  BookOpen,
  CalendarDays,
  ClipboardCheck,
  ClipboardList,
  GraduationCap,
  LifeBuoy,
  LibraryBig,
  Sparkles,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { api, date } from '../../../shared/api'
import type { Dashboard } from '../../../shared/types'
import { Badge, CourseCard, LoadState } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { useAuth } from '../../auth/context/AuthContext'
import { LearningSpotlight } from '../components/LearningSpotlight'
import { LearningBookIllustration } from '../../../shared/illustrations/LearningBookIllustration'

const stats = [
  { key: 'totalCourses', label: '可选课程', icon: BookOpen, tone: 'blue', to: '/courses' },
  { key: 'openClasses', label: '正在招生班级', icon: CalendarDays, tone: 'green', to: '/classes' },
  { key: 'pendingOrders', label: '待缴费订单', icon: ClipboardList, tone: 'amber', to: '/orders' },
  {
    key: 'activeLearning',
    label: '学习中课程',
    icon: GraduationCap,
    tone: 'blue',
    to: '/learning',
  },
] as const
const shortcuts = [
  { to: '/assessment', title: '考试中心', icon: ClipboardCheck, tone: 'blue' },
  { to: '/knowledge', title: '知识库', icon: LibraryBig, tone: 'blue' },
  { to: '/support', title: '学员服务', icon: LifeBuoy, tone: 'green' },
]

export function DashboardPage() {
  const { user } = useAuth()
  const request = useRequest(() => api<Dashboard>('/dashboard'))
  const data = request.data
  return (
    <div className="learner-home">
      <header className="home-greeting">
        <div>
          <h1>你好，{user?.displayName}</h1>
        </div>
        <div className="home-today">
          <CalendarDays size={19} />
          {new Date().toLocaleDateString('zh-CN', {
            year: 'numeric',
            month: 'long',
            day: 'numeric',
            weekday: 'long',
          })}
        </div>
      </header>
      <div className="home-hero-grid">
        <section className="home-feature">
          <div className="home-feature-copy">
            <h2>探索职业技能课程</h2>
            <div className="home-feature-actions">
              <Link className="button primary" to="/courses">
                探索课程 <ArrowRight size={17} />
              </Link>
              <Link className="button home-ai-button" to="/assistant">
                <Sparkles size={17} /> 咨询 AI 助手
              </Link>
            </div>
          </div>
          <div className="home-feature-art">
            <LearningBookIllustration />
          </div>
        </section>
        <LearningSpotlight records={data?.learning || []} />
      </div>
      <LoadState {...request} retry={request.refresh}>
        {data && (
          <>
            <div className="home-metrics">
              {stats.map(({ key, label, icon: Icon, tone, to }) => (
                <Link to={to} key={key}>
                  <span className="home-metric-icon" data-tone={tone}>
                    <Icon size={23} strokeWidth={1.7} />
                  </span>
                  <div>
                    <small>{label}</small>
                    <strong>{data[key]}</strong>
                  </div>
                  <ArrowRight size={15} className="metric-arrow" />
                </Link>
              ))}
            </div>
            <div className="home-columns">
              <section>
                <div className="home-section-heading">
                  <div>
                    <h2>热门推荐课程</h2>
                  </div>
                  <Link className="text-link" to="/courses">
                    全部课程 <ArrowRight size={15} />
                  </Link>
                </div>
                <div className="home-course-grid">
                  {data.courses.map((c) => (
                    <CourseCard course={c} key={c.id} />
                  ))}
                </div>
              </section>
              <section className="home-calendar">
                <div className="home-section-heading">
                  <div>
                    <h2>近期开放班级</h2>
                  </div>
                  <Link className="text-link" to="/classes">
                    全部 <ArrowRight size={15} />
                  </Link>
                </div>
                <div className="home-calendar-list">
                  {data.upcoming.map((c) => (
                    <Link
                      to={'/classes?courseId=' + c.courseId}
                      key={c.id}
                      className="home-calendar-row"
                    >
                      <time className="home-calendar-date date-tile" dateTime={c.startDate}>
                        <strong>{date(c.startDate).slice(8, 10)}</strong>
                        <small>{date(c.startDate).slice(5, 7)} 月</small>
                      </time>
                      <div>
                        <strong>{c.name}</strong>
                        <small>
                          {c.format} · 剩余 {c.remaining} 席
                        </small>
                      </div>
                      <Badge status={c.status} />
                    </Link>
                  ))}
                  {!data.upcoming.length && <p className="muted">暂无近期开放班级</p>}
                </div>
              </section>
            </div>
          </>
        )}
      </LoadState>
      <section className="home-shortcuts">
        {shortcuts.map(({ to, title, icon: Icon, tone }) => (
          <Link key={to} to={to}>
            <span className="home-shortcut-icon" data-tone={tone}>
              <Icon size={22} strokeWidth={1.6} />
            </span>
            <div>
              <strong>{title}</strong>
            </div>
            <ArrowRight size={18} />
          </Link>
        ))}
      </section>
    </div>
  )
}
