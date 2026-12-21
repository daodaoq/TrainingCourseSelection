import { useState } from 'react'
import { api } from '../../../shared/api'
import { LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { Filter, matches, Student, Table } from '../components/AdminPageShared'

export function AdminStudents() {
  const r = useRequest(() => api<Student[]>('/admin/students')),
    [keyword, setKeyword] = useState('')
  const rows = (r.data || []).filter((s) =>
    matches(keyword, s.displayName, s.username, s.phone, s.email),
  )
  return (
    <>
      <PageHeader title="学员管理" description="查看平台学员基础档案及联系方式。" />
      <Filter value={keyword} onChange={setKeyword} count={rows.length} />
      <LoadState {...r} retry={r.refresh}>
        <Table headers={['学员编号', '姓名', '登录账号', '联系电话', '邮箱']} count={rows.length}>
          {rows.map((s) => (
            <tr key={s.id}>
              <td>#{s.id}</td>
              <td>
                <div className="table-course">
                  <span className="avatar">{s.displayName[0]}</span>
                  <strong>{s.displayName}</strong>
                </div>
              </td>
              <td>{s.username}</td>
              <td>{s.phone}</td>
              <td>{s.email}</td>
            </tr>
          ))}
        </Table>
      </LoadState>
    </>
  )
}
