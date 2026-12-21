import type { ReactNode } from 'react'
import { Empty } from './ui'

export function AdminTable({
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
