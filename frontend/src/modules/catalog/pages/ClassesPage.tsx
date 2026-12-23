import { CalendarDays, CalendarRange, Search } from 'lucide-react'
import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { api, query } from '../../../shared/api'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import type { Course, TrainingClass } from '../../../shared/types'
import { LoadState } from '../../../shared/ui'
import { IconTile } from '../../../shared/IconTile'
import { useRequest } from '../../../shared/useRequest'
import { ClassCardList } from '../components/ClassCardList'
import { ScheduleIllustration } from '../../../shared/illustrations/ScheduleIllustration'

export function ClassesPage() {
  const [params, setParams] = useSearchParams()
  const [keyword, setKeyword] = useState('')
  const [format, setFormat] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(1)
  const courseId = params.get('courseId') || ''
  const courses = useRequest(() => api<Course[]>('/courses'))
  const request = useRequest(
    () =>
      api<PageResult<TrainingClass>>(
        '/classes/page' + query({ courseId, keyword, format, status, page, size: 10 }),
      ),
    [courseId, keyword, format, status, page],
  )
  return (
    <div className="schedule-page">
      <header className="schedule-heading">
        <div>
          <span className="workspace-kicker">
            <IconTile>
              <CalendarRange size={15} />
            </IconTile>{' '}
            TRAINING SCHEDULE
          </span>
          <h1>开班日历</h1>
        </div>
        <div className="schedule-illustration">
          <ScheduleIllustration />
        </div>
        <div className="schedule-summary">
          <IconTile size="large">
            <CalendarDays size={22} strokeWidth={1.7} />
          </IconTile>
          <strong>{request.data?.total ?? '—'}</strong>
          <span>个符合条件的班级</span>
        </div>
      </header>
      <section className="schedule-filter">
        <div className="search-input">
          <Search size={18} />
          <input
            placeholder="搜索班级、课程或教师…"
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value)
              setPage(1)
            }}
          />
        </div>
        <label>
          课程
          <select
            value={courseId}
            onChange={(e) => {
              setParams(e.target.value ? { courseId: e.target.value } : {})
              setPage(1)
            }}
          >
            <option value="">全部课程</option>
            {courses.data?.map((c) => (
              <option key={c.id} value={c.id}>
                {c.title}
              </option>
            ))}
          </select>
        </label>
        <label>
          形式
          <select
            value={format}
            onChange={(e) => {
              setFormat(e.target.value)
              setPage(1)
            }}
          >
            <option value="">不限</option>
            <option>线上</option>
            <option>线下</option>
          </select>
        </label>
        <label>
          状态
          <select
            value={status}
            onChange={(e) => {
              setStatus(e.target.value)
              setPage(1)
            }}
          >
            <option value="">全部状态</option>
            <option value="OPEN">报名中</option>
            <option value="FULL">已满班</option>
            <option value="STARTED">已开班</option>
            <option value="ENDED">已结束</option>
          </select>
        </label>
      </section>
      <div className="schedule-list-heading">
        <h2>班级排期</h2>
        <span>按开课日期排列 · 学位实时更新</span>
      </div>
      <LoadState {...request} retry={request.refresh}>
        <ClassCardList
          classes={request.data?.items || []}
          refresh={request.refresh}
          variant="schedule"
        />
        {request.data && <Pagination {...request.data} onChange={setPage} />}
      </LoadState>
    </div>
  )
}
