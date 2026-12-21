import { type ReactNode } from 'react'
import type { Assignment, Lesson } from '../../../shared/extendedTypes'
import { Empty } from '../../../shared/ui'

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
        <Empty title="暂无记录" />
      )}
    </section>
  )
}

export type LessonForm = Omit<Lesson, 'id'>

export type AssignmentForm = Omit<Assignment, 'id' | 'createdAt'>
