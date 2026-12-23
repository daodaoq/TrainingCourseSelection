import {
  BookOpen,
  BookOpenCheck,
  CalendarDays,
  ChartNoAxesCombined,
  ClipboardCheck,
  ClipboardList,
  GraduationCap,
  LibraryBig,
  Sparkles,
  Users,
} from 'lucide-react'
import { Logo } from '../../../shared/ui'
import { IconTile } from '../../../shared/IconTile'
import { LoginIllustration, type LoginPortal } from './LoginIllustration'

const portals = {
  student: {
    label: '学员端',
    title: '职业技能培训',
    features: [
      { title: '课程中心', icon: BookOpen, tone: 'blue' },
      { title: '开班报名', icon: CalendarDays, tone: 'green' },
      { title: 'AI 助手', icon: Sparkles, tone: 'blue' },
    ],
  },
  admin: {
    label: '教务端',
    title: '教务管理系统',
    features: [
      { title: '课程班级', icon: LibraryBig, tone: 'blue' },
      { title: '报名订单', icon: ClipboardList, tone: 'amber' },
      { title: '数据统计', icon: ChartNoAxesCombined, tone: 'green' },
    ],
  },
  teacher: {
    label: '讲师端',
    title: '讲师工作台',
    features: [
      { title: '教学计划', icon: BookOpenCheck, tone: 'blue' },
      { title: '学员档案', icon: Users, tone: 'green' },
      { title: '考核评价', icon: ClipboardCheck, tone: 'amber' },
    ],
  },
} as const

export function LoginAside({ portal }: { portal: LoginPortal }) {
  const content = portals[portal]
  return (
    <section className="login-aside">
      <div className="login-brand-row">
        <Logo />
        <span className="login-portal-tag">
          <GraduationCap size={15} /> {content.label}
        </span>
      </div>
      <div className="login-story">
        <h1>{content.title}</h1>
        <div className="login-artwork">
          <LoginIllustration portal={portal} />
        </div>
        <div className="login-feature-list">
          {content.features.map(({ title, icon: Icon, tone }) => (
            <div className="login-feature" key={title}>
              <IconTile size="medium" tone={tone}>
                <Icon size={20} strokeWidth={1.8} />
              </IconTile>
              <strong>{title}</strong>
            </div>
          ))}
        </div>
      </div>
    </section>
  )
}
