import {
  CalendarDays,
  ChartNoAxesCombined,
  CircleDollarSign,
  ClipboardList,
  TrendingUp,
  Users,
} from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, money, query } from '../../../shared/api'
import { AdminTable } from '../../../shared/AdminTable'
import { IconTile } from '../../../shared/IconTile'
import { LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'

type Trend = { date: string; orders: number; paidOrders: number; payments: number; refunds: number }
type Report = {
  from: string
  to: string
  summary: {
    orders: number
    paid: number
    refunded: number
    learners: number
    payments: number
    refunds: number
    netRevenue: number
    conversion: number
    openWarnings: number
    pendingApprovals: number
  }
  trend: Trend[]
  courses: {
    courseId: number
    title: string
    orders: number
    paid: number
    refunded: number
    netRevenue: number
  }[]
  classes: {
    classId: number
    className: string
    courseTitle: string
    capacity: number
    taken: number
    startDate: string
  }[]
  approvals: { name: string; count: number }[]
  warnings: { name: string; count: number }[]
}
const names: Record<string, string> = {
  PENDING: '待审批',
  APPROVED: '已通过',
  REJECTED: '已驳回',
  WITHDRAWN: '已撤回',
  OPEN: '待跟进',
  FOLLOWED_UP: '已跟进',
  RESOLVED: '已解除',
}
function localDate(value: Date) {
  return (
    value.getFullYear() +
    '-' +
    String(value.getMonth() + 1).padStart(2, '0') +
    '-' +
    String(value.getDate()).padStart(2, '0')
  )
}
function trendRange(days: number) {
  const end = new Date(),
    start = new Date()
  start.setDate(start.getDate() - days + 1)
  return { from: localDate(start), to: localDate(end) }
}

function TrendChart({ rows, cash }: { rows: Trend[]; cash: boolean }) {
  const width = 720,
    height = 220,
    pad = 36
  const max = Math.max(
    1,
    ...rows.flatMap((row) =>
      cash ? [Number(row.payments), Number(row.refunds)] : [row.orders, row.paidOrders],
    ),
  )
  const plotWidth = width - pad * 2,
    plotHeight = height - pad * 2
  const x = (i: number) => pad + ((i + 0.5) * plotWidth) / Math.max(rows.length, 1)
  const y = (n: number) => height - pad - (n / max) * plotHeight
  const primary = rows
    .map((row, i) => x(i) + ',' + y(cash ? Number(row.payments) : row.orders))
    .join(' ')
  const secondary = rows
    .map((row, i) => x(i) + ',' + y(cash ? Number(row.refunds) : row.paidOrders))
    .join(' ')
  return (
    <div className="analytics-chart">
      <svg
        viewBox={'0 0 ' + width + ' ' + height}
        role="img"
        aria-label={cash ? '模拟缴费退费金额趋势' : '新增订单与缴费转化趋势'}
      >
        {Array.from({ length: 5 }, (_, i) => {
          const value = (max * i) / 4
          return (
            <g key={i}>
              <line x1={pad} x2={width - pad} y1={y(value)} y2={y(value)} stroke="var(--line)" />
              <text x={pad - 6} y={y(value) + 4} textAnchor="end">
                {Math.round(value)}
              </text>
            </g>
          )
        })}
        {rows.length > 0 && (
          <>
            <polyline
              points={primary}
              fill="none"
              stroke="var(--primary)"
              strokeWidth="2.5"
              strokeLinejoin="round"
            />
            <polyline
              points={secondary}
              fill="none"
              stroke="var(--success)"
              strokeWidth="2"
              strokeDasharray="5 4"
            />
            {rows.map((row, i) => (
              <g key={row.date}>
                {rows.length <= 45 && (
                  <circle
                    cx={x(i)}
                    cy={y(cash ? Number(row.payments) : row.orders)}
                    r={3}
                    fill="var(--primary)"
                  >
                    <title>
                      {row.date}：{cash ? money(row.payments) : row.orders + ' 单'}
                    </title>
                  </circle>
                )}
                {(i === 0 ||
                  i === rows.length - 1 ||
                  i % Math.max(1, Math.ceil(rows.length / 6)) === 0) && (
                  <text x={x(i)} y={height - 12} textAnchor="middle">
                    {row.date.slice(5)}
                  </text>
                )}
              </g>
            ))}
          </>
        )}
      </svg>
      <div className="analytics-legend">
        <span>
          <i className="legend-primary" />
          {cash ? '缴费金额' : '新增报名'}
        </span>
        <span>
          <i className="legend-secondary" />
          {cash ? '退费金额' : '已缴费订单'}
        </span>
      </div>
    </div>
  )
}
export function OperationsAnalyticsPage() {
  const [range, setRange] = useState(() => trendRange(30))
  const [filter, setFilter] = useState(range)
  const [cash, setCash] = useState(false)
  const request = useRequest(
    () => api<Report>('/admin/analytics' + query(filter)),
    [filter.from, filter.to],
  )
  const data = request.data
  return (
    <>
      <PageHeader
        title="运营数据分析"
        description="报名与转化按订单创建日期统计，模拟收支按实际交易流水日期统计；班级余位和预警为当前数据。"
      />
      <form
        className="filter-panel inline-filter analytics-filter"
        onSubmit={(e) => {
          e.preventDefault()
          setFilter(range)
        }}
      >
        <CalendarDays size={18} />
        <input
          aria-label="起始日期"
          type="date"
          required
          value={range.from}
          onChange={(e) => setRange({ ...range, from: e.target.value })}
        />
        <span>至</span>
        <input
          aria-label="结束日期"
          type="date"
          required
          max={localDate(new Date())}
          value={range.to}
          onChange={(e) => setRange({ ...range, to: e.target.value })}
        />
        <button className="button primary">查询</button>
        {[7, 30, 90].map((days) => (
          <button
            className="pill"
            type="button"
            key={days}
            onClick={() => {
              const next = trendRange(days)
              setRange(next)
              setFilter(next)
            }}
          >
            近{days}天
          </button>
        ))}
      </form>
      <LoadState {...request} retry={request.refresh}>
        {data && (
          <>
            <div className="analytics-summary">
              {[
                { name: '新增报名', value: data.summary.orders, Icon: ClipboardList },
                { name: '报名学员', value: data.summary.learners, Icon: Users },
                { name: '缴费转化率', value: data.summary.conversion + '%', Icon: TrendingUp },
                {
                  name: '模拟净收入',
                  value: money(data.summary.netRevenue),
                  Icon: CircleDollarSign,
                },
              ].map(({ name, value, Icon }) => (
                <div className="stat-card" key={name}>
                  <IconTile size="medium">
                    <Icon size={21} />
                  </IconTile>
                  <div>
                    <span>{name}</span>
                    <strong>{value}</strong>
                  </div>
                </div>
              ))}
            </div>
            <div className="analytics-main">
              <section className="panel analytics-trend">
                <div className="panel-heading">
                  <h2>
                    <ChartNoAxesCombined size={19} /> 运营趋势
                  </h2>
                  <div className="pills">
                    <button
                      className={'pill ' + (!cash ? 'selected' : '')}
                      onClick={() => setCash(false)}
                    >
                      报名
                    </button>
                    <button
                      className={'pill ' + (cash ? 'selected' : '')}
                      onClick={() => setCash(true)}
                    >
                      收支
                    </button>
                  </div>
                </div>
                <TrendChart rows={data.trend} cash={cash} />
              </section>
              <section className="panel analytics-funnel">
                <h2>报名转化与收支</h2>
                {[
                  ['新增报名', data.summary.orders],
                  ['已缴费', data.summary.paid],
                  ['已退费', data.summary.refunded],
                ].map(([label, value]) => (
                  <div className="analytics-funnel-row" key={label}>
                    <div>
                      <span>{label}</span>
                      <b>{value}</b>
                    </div>
                    <div className="progress-track">
                      <div
                        style={{
                          width:
                            Math.min(
                              100,
                              (Number(value) / Math.max(data.summary.orders, 1)) * 100,
                            ) + '%',
                        }}
                      />
                    </div>
                  </div>
                ))}
                <div className="key-values">
                  <div>
                    <span>模拟缴费</span>
                    <b>{money(data.summary.payments)}</b>
                  </div>
                  <div>
                    <span>模拟退费</span>
                    <b>{money(data.summary.refunds)}</b>
                  </div>
                </div>
              </section>
            </div>
            <div className="analytics-main analytics-status">
              <section className="panel">
                <div className="panel-heading">
                  <h2>变更审批</h2>
                  <Link className="text-link" to="/admin/order-changes">
                    待审批 {data.summary.pendingApprovals}
                  </Link>
                </div>
                {data.approvals.map((row) => (
                  <div className="analytics-status-row" key={row.name}>
                    <span>{names[row.name] || row.name}</span>
                    <b>{row.count}</b>
                  </div>
                ))}
                {!data.approvals.length && <p className="muted">暂无申请</p>}
              </section>
              <section className="panel">
                <div className="panel-heading">
                  <h2>学习预警</h2>
                  <Link className="text-link" to="/admin/warnings">
                    未解除 {data.summary.openWarnings}
                  </Link>
                </div>
                {data.warnings.map((row) => (
                  <div className="analytics-status-row" key={row.name}>
                    <span>{names[row.name] || row.name}</span>
                    <b>{row.count}</b>
                  </div>
                ))}
                {!data.warnings.length && <p className="muted">暂无预警</p>}
              </section>
            </div>
            <section className="analytics-table-section">
              <h2>课程经营排行</h2>
              <AdminTable
                headers={['课程', '报名数', '已缴费', '已退费', '模拟净收入']}
                count={data.courses.length}
              >
                {data.courses.map((row) => (
                  <tr key={row.courseId}>
                    <td>
                      <strong>{row.title}</strong>
                    </td>
                    <td>{row.orders}</td>
                    <td>{row.paid}</td>
                    <td>{row.refunded}</td>
                    <td>{money(row.netRevenue)}</td>
                  </tr>
                ))}
              </AdminTable>
            </section>
            <section className="analytics-table-section">
              <h2>在办班级学位</h2>
              <AdminTable
                headers={['班级', '开始日期', '已用 / 总学位', '剩余', '使用率']}
                count={data.classes.length}
              >
                {data.classes.map((row) => (
                  <tr key={row.classId}>
                    <td>
                      <strong>{row.className}</strong>
                      <small>{row.courseTitle}</small>
                    </td>
                    <td>{row.startDate}</td>
                    <td>
                      {row.taken} / {row.capacity}
                    </td>
                    <td>{row.capacity - row.taken}</td>
                    <td>
                      <div className="class-utilization">
                        <div className="progress-track">
                          <div
                            style={{
                              width:
                                Math.min(100, (row.taken / Math.max(1, row.capacity)) * 100) + '%',
                            }}
                          />
                        </div>
                        <small>{Math.round((row.taken / Math.max(1, row.capacity)) * 100)}%</small>
                      </div>
                    </td>
                  </tr>
                ))}
              </AdminTable>
            </section>
          </>
        )}
      </LoadState>
    </>
  )
}
