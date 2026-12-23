import { Search } from 'lucide-react'
import { useState } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { api, dateTime, query } from '../../../shared/api'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import { LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'

type OrderActivity = {
  id: number
  orderId: number
  orderNo: string
  studentId: number
  eventType: string
  description: string
  createdAt: string
}

export function OrderActivityPage({ admin = false }: { admin?: boolean }) {
  const [keyword, setKeyword] = useState('')
  const [type, setType] = useState('')
  const [page, setPage] = useState(1)
  const endpoint = admin ? '/admin/search/order-events' : '/search/order-events'
  const r = useRequest(
    () =>
      api<{ engine: string; page: PageResult<OrderActivity> }>(
        endpoint + query({ keyword, type, page, size: 20 }),
      ),
    [endpoint, keyword, type, page],
  )
  const rows = r.data?.page.items || []
  return (
    <div>
      <PageHeader
        title={admin ? '订单轨迹检索' : '报名动态'}
        description="订单事件异步同步至 Elasticsearch；索引暂不可用时使用 MySQL 查询。"
        action={<span className="tag">{r.data?.engine || '检索服务'}</span>}
      />

      <div className="filter-panel inline-filter">
        <div className="search-input">
          <Search size={18} />
          <input
            placeholder="搜索订单号或操作内容…"
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value)
              setPage(1)
            }}
          />
        </div>
        <select
          value={type}
          onChange={(e) => {
            setType(e.target.value)
            setPage(1)
          }}
        >
          <option value="">全部事件</option>
          <option value="CREATED">创建</option>
          <option value="PAID">缴费</option>
          <option value="TRANSFERRED">转班</option>
          <option value="CANCELLED">取消</option>
          <option value="REFUNDED">退费</option>
          <option value="EXPIRED">超时关闭</option>
          <option value="CHANGE_REQUESTED">提交变更申请</option>
          <option value="CHANGE_APPROVED">审批通过</option>
          <option value="CHANGE_REJECTED">审批驳回</option>
          <option value="CHANGE_WITHDRAWN">撤回申请</option>
        </select>
        <span className="muted">共 {r.data?.page.total || 0} 条记录</span>
      </div>
      <LoadState {...r} retry={r.refresh}>
        <AdminTable
          headers={
            admin
              ? ['订单号', '学员编号', '事件', '操作说明', '发生时间']
              : ['订单号', '事件', '操作说明', '发生时间']
          }
          count={rows.length}
        >
          {rows.map((row) => (
            <tr key={row.id}>
              <td>
                <strong>{row.orderNo}</strong>
              </td>
              {admin && <td>#{row.studentId}</td>}
              <td>
                <span className="tag">{row.eventType}</span>
              </td>
              <td>{row.description}</td>
              <td>{dateTime(row.createdAt)}</td>
            </tr>
          ))}
        </AdminTable>
        {r.data && (
          <Pagination
            page={r.data.page.page}
            totalPages={r.data.page.totalPages}
            total={r.data.page.total}
            onChange={setPage}
          />
        )}
      </LoadState>
    </div>
  )
}
