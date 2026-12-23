import { HeadingWithHelp } from '../../../shared/HelpTip'
import {
  AlertCircle,
  ArrowLeftRight,
  CalendarDays,
  Check,
  ChevronRight,
  ClipboardList,
  RotateCcw,
  Wallet,
} from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, date, dateTime, message, money, post, query } from '../../../shared/api'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import type { Order, TrainingClass } from '../../../shared/types'
import { Badge, CourseIcon, Empty, LoadState, Modal, useToast } from '../../../shared/ui'
import { IconTile } from '../../../shared/IconTile'
import { useRequest } from '../../../shared/useRequest'
import type { OrderChange } from '../changes/types'
import { ChangeBadge } from '../changes/ChangeBadge'
type OrderCenter = {
  totalOrders: number
  pendingOrders: number
  paidOrders: number
  closedOrders: number
  paidAmount: number
  orders: PageResult<Order>
}
type Operation = 'pay' | 'cancel' | 'transfer' | 'refund' | 'detail'
const labels: Record<Operation, string> = {
  pay: '模拟缴费',
  cancel: '取消报名',
  transfer: '转班申请',
  refund: '退费申请',
  detail: '订单详情',
}
export function OrdersPage() {
  const [status, setStatus] = useState(''),
    [chosen, setChosen] = useState<Order>(),
    [op, setOp] = useState<Operation>('detail'),
    [options, setOptions] = useState<TrainingClass[]>([]),
    [target, setTarget] = useState<number>(),
    [busy, setBusy] = useState(false),
    [loadingOptions, setLoadingOptions] = useState(false),
    [page, setPage] = useState(1),
    [keyword, setKeyword] = useState(''),
    [reason, setReason] = useState('')
  const r = useRequest(
    () => api<OrderCenter>('/orders/center' + query({ status, page, keyword, size: 8 })),
    [status, page, keyword],
  )
  const toast = useToast()
  const changes = useRequest(() => api<OrderChange[]>('/orders/changes'))
  const pending = (changes.data || []).filter((row) => row.status === 'PENDING')
  const pendingOrder = (id: number) => pending.find((row) => row.orderId === id)
  function open(o: Order, operation: Operation) {
    setChosen(o)
    setOp(operation)
    setTarget(undefined)
    setReason('')
    setOptions([])
    if (operation === 'transfer') {
      setLoadingOptions(true)
      api<TrainingClass[]>('/orders/' + o.id + '/transfer-options')
        .then(setOptions)
        .catch((e) => toast(message(e), 'error'))
        .finally(() => setLoadingOptions(false))
    }
  }
  async function confirm() {
    if (!chosen) return
    setBusy(true)
    try {
      await post<Order>(
        '/orders/' + chosen.id + '/' + op,
        op === 'transfer' ? { classId: target, reason } : op === 'refund' ? { reason } : undefined,
      )
      toast(op === 'transfer' || op === 'refund' ? '申请已提交，等待教务审批' : labels[op] + '成功')
      changes.refresh()
      setChosen(undefined)
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
      r.refresh()
    } finally {
      setBusy(false)
    }
  }
  const tabs = [
    ['', '全部订单'],
    ['PENDING', '待缴费'],
    ['PAID', '已缴费'],
    ['REFUNDED', '已退费'],
    ['CANCELLED', '已取消'],
    ['EXPIRED', '已过期'],
  ]
  return (
    <div className="orders-page">
      <header className="orders-heading">
        <div>
          <HeadingWithHelp
            as="h1"
            help="待缴费订单保留学位 48 小时。符合条件的已缴费订单可提交转班或退费申请，教务通过后生效。"
            label="报名规则"
          >
            我的报名
          </HeadingWithHelp>
        </div>
        <div className="button-group">
          <Link className="button secondary" to="/orders/changes">
            变更申请{pending.length > 0 ? ' · ' + pending.length : ''}
          </Link>
          <Link className="button primary" to="/courses">
            浏览课程 <ChevronRight size={17} />
          </Link>
        </div>
      </header>
      <div className="orders-desk">
        <aside className="orders-rail">
          <section className="orders-wallet">
            <span>
              <IconTile size="medium">
                <Wallet size={18} />
              </IconTile>{' '}
              培训报名账户
            </span>
            <small>累计已缴金额</small>
            <strong>{money(r.data?.paidAmount || 0)}</strong>
            <div className="orders-wallet-counts">
              <div>
                <span>全部报名</span>
                <b>{r.data?.totalOrders || 0}</b>
              </div>
              <div>
                <span>待缴费</span>
                <b>{r.data?.pendingOrders || 0}</b>
              </div>
            </div>
            <Link to="/finance">
              查看账单与发票 <ChevronRight size={15} />
            </Link>
          </section>
          <Link className="text-link order-assistant-link" to="/assistant">
            咨询报名助手 <ChevronRight size={15} />
          </Link>
        </aside>
        <section className="order-workspace-main">
          <div className="order-section-title">
            <h2>报名记录</h2>
            <small>{r.data?.orders.total ?? 0} 笔记录</small>
          </div>
          <div className="filter-panel order-tabs">
            <div className="pills">
              {tabs.map(([key, label]) => (
                <button
                  className={status === key ? 'pill selected' : 'pill'}
                  key={key}
                  onClick={() => {
                    setStatus(key)
                    setPage(1)
                  }}
                >
                  {label}
                </button>
              ))}
            </div>
            <div className="order-search">
              <input
                value={keyword}
                placeholder="订单号或课程"
                onChange={(e) => {
                  setKeyword(e.target.value)
                  setPage(1)
                }}
              />
              <span className="muted">共 {r.data?.orders.total ?? 0} 笔订单</span>
            </div>
          </div>
          <LoadState {...r} retry={r.refresh}>
            {r.data?.orders.items.length ? (
              <div className="orders-list">
                {r.data.orders.items.map((o) => (
                  <article
                    className={'order-card receipt-card status-' + o.status.toLowerCase()}
                    key={o.id}
                  >
                    <div className="order-top">
                      <span>
                        <IconTile>
                          <ClipboardList size={14} />
                        </IconTile>{' '}
                        订单号：{o.orderNo}
                      </span>
                      <span>{dateTime(o.createdAt)}</span>
                      <Badge status={o.status} />
                    </div>
                    <div className="order-main">
                      <div className="order-course">
                        <CourseIcon icon={o.icon} color={o.color} />
                        <div>
                          <Link to={'/courses/' + o.courseId}>
                            <h3>{o.courseTitle}</h3>
                          </Link>
                          <p>
                            {o.className} · {o.format}
                          </p>
                          <small>
                            <IconTile>
                              <CalendarDays size={14} />
                            </IconTile>
                            {date(o.startDate)} 开课 · {o.instructor}
                          </small>
                        </div>
                      </div>
                      <div className="order-amount">
                        <span>订单金额</span>
                        <strong>{money(o.amount)}</strong>
                        {!!o.pricing?.discountAmount && (
                          <small className="text-success">
                            优惠 -{money(o.pricing.discountAmount)}
                          </small>
                        )}
                      </div>
                    </div>
                    <div className="order-bottom">
                      <span>
                        {o.status === 'PENDING'
                          ? '为你预留了学位，请在 48 小时内完成模拟缴费。'
                          : o.status === 'PAID'
                            ? '报名成功，期待你的学习之旅。'
                            : o.status === 'REFUNDED'
                              ? '模拟退费已完成，原学位已释放。'
                              : o.status === 'EXPIRED'
                                ? '超过 48 小时未缴费，学位已释放。'
                                : '订单已取消，学位已释放。'}
                      </span>
                      <div className="button-group">
                        <button className="button text" onClick={() => open(o, 'detail')}>
                          详情
                        </button>
                        {o.canCancel && (
                          <button className="button secondary" onClick={() => open(o, 'cancel')}>
                            取消
                          </button>
                        )}
                        {o.canPay && (
                          <button className="button primary" onClick={() => open(o, 'pay')}>
                            <Wallet size={15} /> 立即缴费
                          </button>
                        )}
                        {pendingOrder(o.id) && (
                          <Link className="text-link" to="/orders/changes">
                            <ChangeBadge status="PENDING" />
                          </Link>
                        )}
                        {o.canTransfer && !pendingOrder(o.id) && (
                          <button className="button secondary" onClick={() => open(o, 'transfer')}>
                            <ArrowLeftRight size={15} /> 转班
                          </button>
                        )}
                        {o.canRefund && !pendingOrder(o.id) && (
                          <button className="button secondary" onClick={() => open(o, 'refund')}>
                            <RotateCcw size={15} /> 退费
                          </button>
                        )}
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            ) : (
              <div className="panel">
                <Empty title="暂无相关报名记录" detail="你可以前往课程中心，挑选感兴趣的课程。" />
              </div>
            )}
            {r.data && <Pagination {...r.data.orders} onChange={setPage} />}
          </LoadState>
        </section>
      </div>
      {chosen && (
        <Modal
          title={labels[op]}
          onClose={() => {
            if (!busy) setChosen(undefined)
          }}
          footer={
            op === 'detail' ? (
              <button className="button primary" onClick={() => setChosen(undefined)}>
                关闭
              </button>
            ) : (
              <>
                <button
                  className="button secondary"
                  onClick={() => setChosen(undefined)}
                  disabled={busy}
                >
                  取消
                </button>
                <button
                  className="button primary"
                  onClick={confirm}
                  disabled={
                    busy ||
                    (op === 'transfer' && !target) ||
                    ((op === 'transfer' || op === 'refund') && !reason.trim())
                  }
                >
                  {busy ? '正在处理…' : '确认' + labels[op]}
                </button>
              </>
            )
          }
        >
          <div className="modal-course">
            <CourseIcon icon={chosen.icon} color={chosen.color} />
            <div>
              <strong>{chosen.courseTitle}</strong>
              <p>{chosen.className}</p>
            </div>
            <Badge status={chosen.status} />
          </div>
          <div className="key-values">
            <div>
              <span>订单编号</span>
              <b>{chosen.orderNo}</b>
            </div>
            <div>
              <span>开课日期</span>
              <b>{chosen.startDate}</b>
            </div>
            <div>
              <span>订单金额</span>
              <strong className="accent">{money(chosen.amount)}</strong>
            </div>
          </div>
          {op === 'transfer' && (
            <>
              <h3 className="modal-subtitle">选择目标班级</h3>
              {loadingOptions ? (
                <p className="muted">正在查询可转班级…</p>
              ) : options.length ? (
                <div className="transfer-options">
                  {options.map((c) => (
                    <label
                      className={'transfer-option ' + (target === c.id ? 'selected' : '')}
                      key={c.id}
                    >
                      <input
                        type="radio"
                        name="class"
                        checked={target === c.id}
                        onChange={() => setTarget(c.id)}
                      />
                      <div>
                        <strong>{c.name}</strong>
                        <small>
                          {c.startDate} · {c.schedule} · 余 {c.remaining} 席
                        </small>
                      </div>
                    </label>
                  ))}
                </div>
              ) : (
                <div className="notice">暂无可转入班级。</div>
              )}
            </>
          )}
          {op === 'pay' && (
            <div className="notice">
              <Wallet size={18} /> 模拟缴费，仅用于实训演示，不发生真实资金交易。
            </div>
          )}
          {(op === 'transfer' || op === 'refund') && (
            <label className="field-label">
              申请原因
              <textarea
                rows={3}
                maxLength={500}
                value={reason}
                onChange={(e) => setReason(e.target.value)}
                placeholder="请简要说明变更原因"
              />
            </label>
          )}
          {(op === 'transfer' || op === 'refund') && (
            <div className="notice">
              <AlertCircle size={18} /> 提交后等待教务审批，通过后生效。
            </div>
          )}
          {op === 'cancel' && (
            <div className="notice">
              <AlertCircle size={18} /> 确认取消后，预留的学位将释放。
            </div>
          )}
          {op === 'detail' && (
            <>
              <h3 className="modal-subtitle">订单动态</h3>
              <div className="timeline">
                {chosen.events.map((e) => (
                  <div className="timeline-item" key={e.id}>
                    <span className="timeline-dot">
                      <Check size={11} />
                    </span>
                    <div>
                      <strong>{e.description}</strong>
                      <small>{dateTime(e.createdAt)}</small>
                    </div>
                  </div>
                ))}
              </div>
            </>
          )}
        </Modal>
      )}
    </div>
  )
}
