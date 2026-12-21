import { ArrowRight, BookOpenCheck, GraduationCap } from 'lucide-react'
import { Link } from 'react-router-dom'
import type { Learning } from '../../../shared/types'
import { CourseIcon } from '../../../shared/ui'

export function LearningSpotlight({ records }: { records: Learning[] }) {
  const current = records.find((r) => r.status === 'ACTIVE') || records[0]
  return (
    <section className="home-spotlight">
      <div className="home-spotlight-heading">
        <span>
          <BookOpenCheck size={17} /> 我的学习
        </span>
        <Link to="/learning" className="text-link">
          档案 <ArrowRight size={14} />
        </Link>
      </div>
      {current ? (
        <>
          <div className="home-current">
            <div
              className="home-progress-ring"
              style={{
                background: 'conic-gradient(var(--primary) ' + current.progress + '%, #e8e8e8 0)',
              }}
            >
              <div>
                <strong>{current.progress}%</strong>
                <small>学习进度</small>
              </div>
            </div>
            <div className="home-current-info">
              <CourseIcon icon={current.icon} color={current.color} size="small" />
              <h3>{current.courseTitle}</h3>
              <p>{current.className}</p>
            </div>
          </div>
          <Link className="home-spotlight-action" to={'/teaching?trackId=' + current.id}>
            进入教学中心 <ArrowRight size={18} />
          </Link>
        </>
      ) : (
        <>
          <div className="home-current-empty">
            <GraduationCap size={44} strokeWidth={1.2} />
            <h3>开启你的第一门课程</h3>
            <p>报名后在这里查看学习进度。</p>
          </div>
          <Link className="home-spotlight-action" to="/courses">
            探索课程 <ArrowRight size={18} />
          </Link>
        </>
      )}
    </section>
  )
}
