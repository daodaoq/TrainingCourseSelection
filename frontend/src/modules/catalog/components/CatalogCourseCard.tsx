import { ArrowUpRight, Clock3 } from 'lucide-react'
import { Link } from 'react-router-dom'
import { money } from '../../../shared/api'
import type { Course } from '../../../shared/types'
import { CourseIllustration } from '../../../shared/illustrations/CourseIllustration'

export function CatalogCourseCard({ course }: { course: Course }) {
  return (
    <Link to={'/courses/' + course.id} className="catalog-card">
      <div className={'catalog-card-cover ' + course.color}>
        <span className="catalog-cover-category">{course.category}</span>
        <div className="catalog-cover-art">
          <CourseIllustration icon={course.icon} />
        </div>
      </div>
      <div className="catalog-card-body">
        <div className="catalog-card-meta">
          <span>
            <Clock3 size={14} /> {course.hours} 学时
          </span>
          <span className="catalog-level">{course.level}</span>
        </div>
        <h3>{course.title}</h3>
        <p>{course.summary}</p>
        <div className="catalog-card-footer">
          <strong>{money(course.price)}</strong>
          <span className="catalog-arrow">
            <ArrowUpRight size={18} />
          </span>
        </div>
      </div>
    </Link>
  )
}
