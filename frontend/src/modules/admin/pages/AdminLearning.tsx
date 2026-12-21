import { dateTime } from '../../../shared/api'
import { Pagination } from '../../../shared/Pagination'
import { Badge, LoadState, PageHeader } from '../../../shared/ui'
import { AdminLearningEntry, Filter, Table } from '../components/AdminPageShared'
import { useAdminRecords } from '../hooks/useAdminRecords'

export function AdminLearning() {
  const r = useAdminRecords<AdminLearningEntry>('/admin/learning/page')
  const rows = r.data?.items || []
  return (
    <>
      <PageHeader title="学习档案" description="跟踪全体学员的课程进度、班级分配和学习状态。" />
      <Filter
        value={r.keyword}
        onChange={r.setKeyword}
        count={r.data?.total || 0}
        placeholder="搜索学员、课程、班级…"
      />
      <div className="pills admin-status">
        {[
          ['', '全部'],
          ['ACTIVE', '学习中'],
          ['COMPLETED', '已完成'],
          ['CLOSED', '已关闭'],
        ].map(([key, label]) => (
          <button
            key={key}
            className={'pill ' + (r.status === key ? 'selected' : '')}
            onClick={() => r.setStatus(key)}
          >
            {label}
          </button>
        ))}
      </div>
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
        {r.data && (
          <Pagination
            page={r.data.page}
            totalPages={r.data.totalPages}
            total={r.data.total}
            onChange={r.setPage}
          />
        )}
      </LoadState>
    </>
  )
}
