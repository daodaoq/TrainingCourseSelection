import { Search } from 'lucide-react'
import { useState } from 'react'
import { api, dateTime, query } from '../../../shared/api'
import type { WaitlistEntry } from '../../../shared/extendedTypes'
import { Badge, LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { Table } from '../components/AdminExtendedShared'

export function AdminWaitlist() {
  const [status, setStatus] = useState(''),
    [keyword, setKeyword] = useState('')
  const r = useRequest(() => api<WaitlistEntry[]>('/admin/waitlist' + query({ status })), [status])
  const rows = (r.data || []).filter((x) =>
    (x.studentName + x.className + x.courseTitle).includes(keyword),
  )
  return (
    <>
      <PageHeader
        title="候补队列管理"
        description="监控排队顺序、学位领取和过期状态，确保招生容量公平分配。"
        action={
          <button className="button secondary" onClick={r.refresh}>
            刷新队列
          </button>
        }
      />
      <div className="filter-panel inline-filter">
        <div className="search-input">
          <Search size={18} />
          <input
            placeholder="搜索学员或班级"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
          />
        </div>
        <select value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">全部状态</option>
          <option value="WAITING">排队中</option>
          <option value="OFFERED">待领取</option>
          <option value="FULFILLED">已领取</option>
          <option value="CANCELLED">已取消</option>
          <option value="EXPIRED">已过期</option>
        </select>
      </div>
      <LoadState {...r} retry={r.refresh}>
        <Table
          headers={['候补编号', '学员', '班级', '排队顺位', '剩余学位', '领取截止', '状态']}
          count={rows.length}
        >
          {rows.map((e) => (
            <tr key={e.id}>
              <td>#{e.id}</td>
              <td>{e.studentName}</td>
              <td>
                <strong>{e.className}</strong>
                <small>{e.courseTitle}</small>
              </td>
              <td>{e.position || '—'}</td>
              <td>{e.remaining}</td>
              <td>{e.expiresAt ? dateTime(e.expiresAt) : '—'}</td>
              <td>
                <Badge status={e.status} />
              </td>
            </tr>
          ))}
        </Table>
      </LoadState>
      <div className="notice">
        待支付订单 48 小时过期，候补领取资格 24 小时过期。系统定时扫描并自动推进队列。
      </div>
    </>
  )
}
