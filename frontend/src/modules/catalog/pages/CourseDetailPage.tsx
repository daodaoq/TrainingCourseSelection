import {
  ArrowLeft,
  ArrowRight,
  BookOpen,
  CalendarDays,
  CheckCircle2,
  Clock3,
  Heart,
  Users,
} from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { api, message, money, post } from '../../../shared/api'
import type { Favorite } from '../../../shared/extendedTypes'
import type { Course, TrainingClass } from '../../../shared/types'
import { CourseCard, LoadState, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { CourseReviewSection } from '../../evaluation/components/CourseReviewSection'
import { ClassCardList } from '../components/ClassCardList'
import { CourseIllustration } from '../../../shared/illustrations/CourseIllustration'

interface CourseOverview {
  course: Course
  classes: TrainingClass[]
  availableClasses: number
  availableSeats: number
  nearestStartDate?: string
  relatedCourses: Course[]
}
export function CourseDetailPage() {
  const { id } = useParams()
  const favorites = useRequest(() => api<Favorite[]>('/support/favorites'))
  const toast = useToast()
  const isFavorite = favorites.data?.some((f) => f.course.id === Number(id))
  const request = useRequest(() => api<CourseOverview>('/courses/' + id + '/overview'), [id])
  async function toggleFavorite() {
    try {
      if (isFavorite) await api('/support/favorites/' + id, { method: 'DELETE' })
      else await post('/support/favorites/' + id)
      favorites.refresh()
      toast(isFavorite ? '已移除收藏' : '课程已收藏')
    } catch (e) {
      toast(message(e), 'error')
    }
  }
  const data = request.data
  return (
    <div className="course-detail-page">
      <Link className="back-link" to="/courses">
        <ArrowLeft size={16} /> 返回课程中心
      </Link>
      <LoadState {...request} retry={request.refresh}>
        {data && (
          <>
            <section className={'course-detail-banner ' + data.course.color}>
              <div className="course-detail-banner-copy">
                <span className="workspace-kicker">
                  {data.course.category} / {data.course.level}
                </span>
                <h1>{data.course.title}</h1>
                <p>{data.course.summary}</p>
                <div className="detail-meta">
                  <span>
                    <Clock3 size={16} />
                    {data.course.hours} 学时
                  </span>
                  <span>
                    <BookOpen size={16} />
                    {data.course.level}
                  </span>
                  <span>
                    <CalendarDays size={16} />
                    {data.classes.length} 个开班计划
                  </span>
                </div>
              </div>
              <div className="course-detail-art">
                <CourseIllustration icon={data.course.icon} />
              </div>
            </section>
            <div className="course-detail-layout">
              <div className="course-detail-main">
                <nav className="course-section-nav" aria-label="课程内容导航">
                  <a href="#course-introduction">课程介绍</a>
                  <a href="#syllabus">教学大纲</a>
                  <a href="#class-plans">开班计划</a>
                  <a href="#course-reviews">课程评价</a>
                </nav>
                <section className="detail-content-block" id="course-introduction">
                  <span className="workspace-kicker">01 / INTRODUCTION</span>
                  <h2>课程介绍</h2>
                  <p>{data.course.description}</p>
                  <div className="detail-audience">
                    <Users size={22} strokeWidth={1.6} />
                    <div>
                      <h3>适合人群</h3>
                      <p>{data.course.audience}</p>
                    </div>
                  </div>
                </section>
                <section className="detail-content-block" id="syllabus">
                  <span className="workspace-kicker">02 / SYLLABUS</span>
                  <h2>教学大纲</h2>
                  <ul className="syllabus">
                    {data.course.syllabus.split('|').map((item, i) => (
                      <li key={i}>
                        <span className="chapter-number">{String(i + 1).padStart(2, '0')}</span>
                        {item}
                        <CheckCircle2 size={16} />
                      </li>
                    ))}
                  </ul>
                </section>
                <section className="detail-content-block detail-plans-block" id="class-plans">
                  <span className="workspace-kicker">03 / SCHEDULE</span>
                  <h2>开班计划</h2>
                  <p>选择适合你时间的班级，查看实际剩余学位。</p>
                  <ClassCardList classes={data.classes} refresh={request.refresh} />
                </section>
                <CourseReviewSection courseId={data.course.id} key={data.course.id} />
              </div>
              <aside className="course-booking-card">
                <span className="workspace-kicker">ENROLLMENT</span>
                <h2>课程报名</h2>
                <span className="muted">培训费用</span>
                <strong className="course-booking-price">{money(data.course.price)}</strong>
                <div className="course-booking-facts">
                  <div>
                    <CalendarDays size={17} />
                    <span>开放班级</span>
                    <b>{data.availableClasses} 个</b>
                  </div>
                  <div>
                    <Users size={17} />
                    <span>可报名学位</span>
                    <b>{data.availableSeats} 席</b>
                  </div>
                  <div>
                    <Clock3 size={17} />
                    <span>最近开课</span>
                    <b>{data.nearestStartDate || '待定'}</b>
                  </div>
                </div>
                <a href="#class-plans" className="button primary">
                  选择开班计划 <ArrowRight size={17} />
                </a>
                <button className="button secondary" onClick={toggleFavorite}>
                  <Heart size={17} fill={isFavorite ? 'currentColor' : 'none'} />
                  {isFavorite ? '已收藏' : '收藏课程'}
                </button>
                <Link className="text-link" to="/assistant">
                  想了解更多？咨询 AI 助手 <ArrowRight size={15} />
                </Link>
              </aside>
            </div>
            {data.relatedCourses.length > 0 && (
              <section className="detail-related">
                <div className="section-heading">
                  <div>
                    <span className="workspace-kicker">RELATED COURSES</span>
                    <h2>同类推荐课程</h2>
                  </div>
                  <Link to="/courses" className="text-link">
                    查看课程库 <ArrowRight size={14} />
                  </Link>
                </div>
                <div className="course-grid">
                  {data.relatedCourses.map((c) => (
                    <CourseCard key={c.id} course={c} />
                  ))}
                </div>
              </section>
            )}
          </>
        )}
      </LoadState>
    </div>
  )
}
