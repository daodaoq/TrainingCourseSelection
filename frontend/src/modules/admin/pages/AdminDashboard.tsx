import { ArrowRight, BookOpen, CalendarDays, ClipboardList, Users, Wallet } from 'lucide-react'
import { Link } from 'react-router-dom'
import { api, dateTime, money } from '../../../shared/api'
import { Badge, LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { AdminSummary, Table } from '../components/AdminPageShared'

export function AdminDashboard() {
  const r = useRequest(() => api<AdminSummary>('/admin/dashboard'))
  const cards = [
    { label: '培训学员', value: r.data?.students, icon: Users, color: 'blue' },
    { label: '课程数量', value: r.data?.courses, icon: BookOpen, color: 'purple' },
    { label: '班级数量', value: r.data?.classes, icon: CalendarDays, color: 'green' },
    { label: '报名订单', value: r.data?.orders, icon: ClipboardList, color: 'orange' },
  ]
  return (
    <>
      <PageHeader title="教务概览" description="实时了解培训课程、学员报名与教学运营情况。" />
      <LoadState {...r} retry={r.refresh}>
        <div className="stats-grid">
          {cards.map((c) => (
            <div className="stat-card" key={c.label}>
              <span className={'stat-icon ' + c.color}>
                <c.icon size={21} />
              </span>
              <div>
                <span>{c.label}</span>
                <strong>{c.value}</strong>
              </div>
            </div>
          ))}
        </div>
        <div className="admin-kpi">
          <div className="panel">
            <span className="stat-icon green">
              <Wallet size={22} />
            </span>
            <div>
              <small>已缴费订单金额（模拟）</small>
              <h2>{money(r.data?.paidRevenue || 0)}</h2>
            </div>
          </div>
          <div className="panel">
            <span className="stat-icon purple">
              <CalendarDays size={22} />
            </span>
            <div>
              <small>可报名班级</small>
              <h2>{r.data?.openClasses}</h2>
            </div>
          </div>
          <div className="panel">
            <span className="stat-icon orange">
              <ClipboardList size={22} />
            </span>
            <div>
              <small>待缴费订单</small>
              <h2>{r.data?.pendingOrders}</h2>
            </div>
          </div>
        </div>
        <div className="section-heading">
          <div>
            <h2>最新报名订单</h2>
            <p>跟踪最新报名业务动态。</p>
          </div>
          <Link className="text-link" to="/admin/orders">
            全部订单 <ArrowRight size={16} />
          </Link>
        </div>
        <Table
          headers={['学员', '课程／班级', '订单金额', '报名时间', '订单状态']}
          count={r.data?.recentOrders.length || 0}
        >
          {r.data?.recentOrders.map((a) => (
            <tr key={a.order.id}>
              <td>
                <strong>{a.studentName}</strong>
                <small>{a.username}</small>
              </td>
              <td>
                {a.order.courseTitle}
                <small>{a.order.className}</small>
              </td>
              <td>{money(a.order.amount)}</td>
              <td>{dateTime(a.order.createdAt)}</td>
              <td>
                <Badge status={a.order.status} />
              </td>
            </tr>
          ))}
        </Table>
      </LoadState>
    </>
  )
}
