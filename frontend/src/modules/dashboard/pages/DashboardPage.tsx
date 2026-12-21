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
  { key: 'totalCourses', label: '可选课程', icon: BookOpen, to: '/courses' },
  { key: 'openClasses', label: '正在招生班级', icon: CalendarDays, to: '/classes' },
  { key: 'pendingOrders', label: '待缴费订单', icon: ClipboardList, to: '/orders' },
  { key: 'activeLearning', label: '学习中课程', icon: GraduationCap, to: '/learning' },
] as const
const shortcuts = [
  { to: '/assessment', title: '考试中心', desc: '查看考试及成绩', icon: ClipboardCheck },
  { to: '/knowledge', title: '知识库', desc: '查找规则与个人资料', icon: LibraryBig },
  { to: '/support', title: '学员服务', desc: '咨询与通知', icon: LifeBuoy },
]

export function DashboardPage() {
  const { user } = useAuth()
  const request = useRequest(() => api<Dashboard>('/dashboard'))
  const data = request.data
  return (
    <div className="learner-home">
      <header className="home-greeting">
        <div>
          <span className="workspace-kicker">MY LEARNING SPACE</span>
          <h1>你好，{user?.displayName}</h1>
          <p>每一次学习，都是向前走的一小步。</p>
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
            <span className="home-feature-tag">
              <Sparkles size={15} /> 你的职业学习伙伴
            </span>
            <h2>
              发现新的技能，
              <br />
              迈向更好的自己。
            </h2>
            <p>从挑选课程到报名、学习与考核，把每一步学习安排得清清楚楚。</p>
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
              {stats.map(({ key, label, icon: Icon, to }) => (
                <Link to={to} key={key}>
                  <Icon size={23} strokeWidth={1.6} />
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
                    <span className="workspace-kicker">EXPLORE</span>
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
                    <span className="workspace-kicker">UPCOMING</span>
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
                      <time className="home-calendar-date" dateTime={c.startDate}>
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
                <div className="home-calendar-note">
                  <CalendarDays size={16} /> 开班时间以实际班级计划为准
                </div>
              </section>
            </div>
          </>
        )}
      </LoadState>
      <section className="home-shortcuts">
        {shortcuts.map(({ to, title, desc, icon: Icon }) => (
          <Link key={to} to={to}>
            <span className="home-shortcut-icon">
              <Icon size={22} strokeWidth={1.6} />
            </span>
            <div>
              <strong>{title}</strong>
              <small>{desc}</small>
            </div>
            <ArrowRight size={18} />
          </Link>
        ))}
      </section>
      <footer className="page-footer">学途无忧 · 与每一个努力学习的你同行</footer>
    </div>
  )
}
