import { Search } from 'lucide-react'
import { type ReactNode } from 'react'
import type { Course, Learning, Order, TrainingClass } from '../../../shared/types'
import { Empty } from '../../../shared/ui'

export type AdminOrder = { studentName: string; username: string; order: Order }

export type AdminLearningEntry = { studentName: string; username: string; record: Learning }

export type Student = {
  id: number
  username: string
  displayName: string
  phone: string
  email: string
}

export type AdminSummary = {
  students: number
  courses: number
  classes: number
  orders: number
  paidRevenue: number
  openClasses: number
  pendingOrders: number
  recentOrders: AdminOrder[]
}

export function Table({
  headers,
  children,
  count,
}: {
  headers: string[]
  children: ReactNode
  count: number
}) {
  return (
    <section className="panel admin-table-wrap">
      {count ? (
        <div className="table-scroll">
          <table className="admin-table">
            <thead>
              <tr>
                {headers.map((h) => (
                  <th key={h}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>{children}</tbody>
          </table>
        </div>
      ) : (
        <Empty title="暂无相关记录" />
      )}
    </section>
  )
}

export function Filter({
  value,
  onChange,
  placeholder = '搜索关键词…',
  count,
}: {
  value: string
  onChange: (v: string) => void
  placeholder?: string
  count: number
}) {
  return (
    <div className="filter-panel admin-filter">
      <div className="search-input">
        <Search size={18} />
        <input value={value} onChange={(e) => onChange(e.target.value)} placeholder={placeholder} />
      </div>
      <span className="muted">共 {count} 条记录</span>
    </div>
  )
}

export function matches(keyword: string, ...values: unknown[]) {
  return values.join(' ').toLowerCase().includes(keyword.trim().toLowerCase())
}

export type CourseForm = Omit<Course, 'id'>

export const blankCourse: CourseForm = {
  title: '',
  category: '信息技术',
  level: '入门',
  summary: '',
  description: '',
  audience: '',
  syllabus: '',
  hours: 32,
  price: 1000,
  icon: 'code',
  color: 'blue',
}

export type ClassForm = Pick<
  TrainingClass,
  | 'courseId'
  | 'name'
  | 'instructor'
  | 'location'
  | 'format'
  | 'schedule'
  | 'startDate'
  | 'endDate'
  | 'capacity'
>
