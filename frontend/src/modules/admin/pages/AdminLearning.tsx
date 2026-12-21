import { useState } from 'react'
import { api, dateTime } from '../../../shared/api'
import { Badge, LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { AdminLearningEntry, Filter, matches, Table } from '../components/AdminPageShared'

export function AdminLearning() {
  const r = useRequest(() => api<AdminLearningEntry[]>('/admin/learning')),
    [keyword, setKeyword] = useState('')
  const rows = (r.data || []).filter((a) =>
    matches(keyword, a.studentName, a.record.courseTitle, a.record.className),
  )
  return (
    <>
      <PageHeader title="学习档案" description="跟踪全体学员的课程进度、班级分配和学习状态。" />
      <Filter value={keyword} onChange={setKeyword} count={rows.length} />
      <LoadState {...r} retry={r.refresh}>
        <Table
          headers={['学员', '课程／班级', '学习进度', '学习状态', '最近更新']}
          count={rows.length}
        >
          {rows.map((a) => (
            <tr key={a.record.id}>
              <td>
                <strong>{a.studentName}</strong>
                <small>{a.username}</small>
              </td>
              <td>
                {a.record.courseTitle}
                <small>{a.record.className}</small>
              </td>
              <td>
                <div className="table-progress">
                  <div className="progress-track">
                    <div style={{ width: a.record.progress + '%' }} />
                  </div>
                  <b>{a.record.progress}%</b>
                </div>
              </td>
              <td>
                <Badge status={a.record.status} />
              </td>
              <td>{dateTime(a.record.updatedAt)}</td>
            </tr>
          ))}
        </Table>
      </LoadState>
    </>
  )
}
