import { Eye } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { dateTime, money } from '../../../shared/api'
import { Pagination } from '../../../shared/Pagination'
import { Badge, LoadState, Modal, PageHeader } from '../../../shared/ui'
import { AdminOrder, Filter, Table } from '../components/AdminPageShared'
import { useAdminRecords } from '../hooks/useAdminRecords'

export function AdminOrders() {
  const r = useAdminRecords<AdminOrder>('/admin/orders/page')
  const [detail, setDetail] = useState<AdminOrder>()
  const rows = r.data?.items || []
  return (
    <>
      <PageHeader
        title="报名订单"
        action={
          <Link className="button secondary" to="/admin/order-changes">
            转班退费审批
          </Link>
        }
      />
      <Filter
        value={r.keyword}
        onChange={r.setKeyword}
        count={r.data?.total || 0}
        placeholder="搜索学员、课程、订单号…"
      />
      <div className="pills admin-status">
        {[
          ['', '全部'],
          ['PENDING', '待缴费'],
          ['PAID', '已缴费'],
          ['CANCELLED', '已取消'],
          ['REFUNDED', '已退费'],
        ].map(([k, v]) => (
          <button
            key={k}
            className={'pill ' + (r.status === k ? 'selected' : '')}
            onClick={() => r.setStatus(k)}
          >
            {v}
          </button>
        ))}
      </div>
      <LoadState {...r} retry={r.refresh}>
        <Table
          headers={['学员', '订单编号', '课程／班级', '金额', '报名时间', '状态', '操作']}
          count={rows.length}
        >
          {rows.map((a) => (
            <tr key={a.order.id}>
              <td>
                <strong>{a.studentName}</strong>
                <small>{a.username}</small>
              </td>
              <td>{a.order.orderNo}</td>
              <td>
                {a.order.courseTitle}
                <small>{a.order.className}</small>
              </td>
              <td>{money(a.order.amount)}</td>
              <td>{dateTime(a.order.createdAt)}</td>
              <td>
                <Badge status={a.order.status} />
              </td>
              <td>
                <button className="button secondary" onClick={() => setDetail(a)}>
                  <Eye size={15} /> 详情
                </button>
              </td>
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
      {detail && (
        <Modal
          title="报名订单详情"
          onClose={() => setDetail(undefined)}
          footer={
            <button className="button primary" onClick={() => setDetail(undefined)}>
              关闭
            </button>
          }
        >
          <div className="key-values">
            <div>
              <span>学员</span>
              <b>
                {detail.studentName} ({detail.username})
              </b>
            </div>
            <div>
              <span>订单编号</span>
              <b>{detail.order.orderNo}</b>
            </div>
            <div>
              <span>班级</span>
              <b>{detail.order.className}</b>
            </div>
            <div>
              <span>金额</span>
              <b>{money(detail.order.amount)}</b>
            </div>
            <div>
              <span>状态</span>
              <Badge status={detail.order.status} />
            </div>
          </div>
          <h3 className="modal-subtitle">操作记录</h3>
          {detail.order.events.map((e) => (
            <div className="admin-event" key={e.id}>
              <strong>{e.description}</strong>
              <small>{dateTime(e.createdAt)}</small>
            </div>
          ))}
        </Modal>
      )}
    </>
  )
}
