import { Search, ShieldCheck } from 'lucide-react'
import { useState } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { api, dateTime, query } from '../../../shared/api'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import { LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
interface Audit {
  id: number
  actorName: string
  requestId?: string
  method: string
  targetPath: string
  httpStatus: number
  durationMs: number
  createdAt: string
}
export function AdminAuditPage() {
  const [page, setPage] = useState(1),
    [keyword, setKeyword] = useState(''),
    [method, setMethod] = useState('')
  const r = useRequest(
    () => api<PageResult<Audit>>('/admin/audit' + query({ page, keyword, method })),
    [page, keyword, method],
  )
  return (
    <>
      <PageHeader
        title="管理员操作审计"
        description="记录教务管理写操作、请求标识、响应状态和耗时，支持按路径检索。"
      />
      <div className="filter-panel inline-filter">
        <div className="search-input">
          <Search size={18} />
          <input
            placeholder="操作人、请求路径或请求 ID"
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value)
              setPage(1)
            }}
          />
        </div>
        <select
          value={method}
          onChange={(e) => {
            setMethod(e.target.value)
            setPage(1)
          }}
        >
          <option value="">全部操作</option>
          <option>POST</option>
          <option>PUT</option>
          <option>DELETE</option>
        </select>
      </div>
      <LoadState {...r} retry={r.refresh}>
        <AdminTable
          headers={['操作人', '请求方法／路径', '请求 ID', '状态码', '耗时', '操作时间']}
          count={r.data?.items.length || 0}
        >
          {r.data?.items.map((a) => (
            <tr key={a.id}>
              <td>{a.actorName}</td>
              <td>
                <span className="tag">{a.method}</span>
                <small>{a.targetPath}</small>
              </td>
              <td className="wrap-cell">
                <code className="audit-id">{a.requestId || '—'}</code>
              </td>
              <td>
                <span className={'badge ' + (a.httpStatus < 400 ? 'open' : 'pending')}>
                  {a.httpStatus}
                </span>
              </td>
              <td>{a.durationMs} ms</td>
              <td>{dateTime(a.createdAt)}</td>
            </tr>
          ))}
        </AdminTable>
        {r.data && <Pagination {...r.data} onChange={setPage} />}
      </LoadState>
      <div className="notice">
        <ShieldCheck size={18} /> 审计日志只记录请求元数据，不记录密码、模型密钥或私有聊天正文。
      </div>
    </>
  )
}
