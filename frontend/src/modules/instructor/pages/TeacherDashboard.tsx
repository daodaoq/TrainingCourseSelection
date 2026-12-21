import {
  ArrowRight,
  BookOpenCheck,
  CalendarDays,
  ClipboardCheck,
  GraduationCap,
  MapPin,
  Users,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { Badge, CourseIcon, Empty, LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { teacherApi } from '../api'

export function TeacherDashboard() {
  const request = useRequest(teacherApi.dashboard)
  const dashboard = request.data
  return (
    <>
      <PageHeader
        title="我的授课"
        description="在这里查看负责的班级，安排教学计划，跟进学习与考核情况。"
      />
      <LoadState {...request} retry={request.refresh}>
        {dashboard && (
          <>
            <section className="teacher-hero">
              <div>
                <span className="eyebrow">
                  <GraduationCap size={16} /> 教学工作台
                </span>
                <h2>你好，{dashboard.displayName}</h2>
                <p>授课方向：{dashboard.specialty}。今天也一起帮助学员进步吧。</p>
              </div>
              <div className="teacher-hero-icon">
                <BookOpenCheck size={58} strokeWidth={1.4} />
              </div>
            </section>
            <div className="teacher-stat-grid">
              {[
                {
                  label: '授课班级',
                  value: dashboard.classCount,
                  icon: CalendarDays,
                  color: 'blue',
                },
                { label: '在班学员', value: dashboard.studentCount, icon: Users, color: 'green' },
                {
                  label: '待批改作业',
                  value: dashboard.pendingAssignments,
                  icon: ClipboardCheck,
                  color: 'purple',
                },
                {
                  label: '已排课时',
                  value: dashboard.lessonCount,
                  icon: BookOpenCheck,
                  color: 'blue',
                },
              ].map(({ label, value, icon: Icon, color }) => (
                <div className="stat-card" key={label}>
                  <span className={'stat-icon ' + color}>
                    <Icon size={23} />
                  </span>
                  <div>
                    <span>{label}</span>
                    <strong>{value}</strong>
                  </div>
                </div>
              ))}
            </div>
            <div className="teacher-section-heading">
              <h2>授课班级</h2>
              <span className="muted">共 {dashboard.classes.length} 个班级</span>
            </div>
            {dashboard.classes.length ? (
              <div className="teacher-class-grid">
                {dashboard.classes.map((c) => (
                  <Link
                    className="teacher-class-card panel"
                    key={c.id}
                    to={'/teacher/classes/' + c.id}
                  >
                    <div className="teacher-class-heading">
                      <CourseIcon icon={c.icon} color={c.color} />
                      <Badge status={c.status} />
                    </div>
                    <span className="eyebrow">{c.courseTitle}</span>
                    <h3>{c.name}</h3>
                    <p>
                      <CalendarDays size={16} /> {c.startDate} — {c.endDate}
                    </p>
                    <p>
                      <MapPin size={16} /> {c.format} · {c.location}
                    </p>
                    <p>
                      <Users size={16} /> 学位 {c.taken}/{c.capacity}
                    </p>
                    <div className="teacher-card-footer">
                      进入班级教学 <ArrowRight size={18} />
                    </div>
                  </Link>
                ))}
              </div>
            ) : (
              <Empty title="暂未分配授课班级" detail="请联系教务管理员分配班级。" />
            )}
          </>
        )}
      </LoadState>
    </>
  )
}
