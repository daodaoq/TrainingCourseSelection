import {
  AlertCircle,
  ArrowLeftRight,
  CalendarDays,
  Check,
  ChevronRight,
  ClipboardList,
  Clock3,
  RotateCcw,
  Wallet,
} from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, date, dateTime, message, money, post, query } from '../../../shared/api'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import type { Order, TrainingClass } from '../../../shared/types'
import { Badge, CourseIcon, Empty, LoadState, Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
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
  transfer: '办理转班',
  refund: '模拟退费',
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
    [keyword, setKeyword] = useState('')
  const r = useRequest(
    () => api<OrderCenter>('/orders/center' + query({ status, page, keyword, size: 8 })),
    [status, page, keyword],
  )
  const toast = useToast()
  function open(o: Order, operation: Operation) {
    setChosen(o)
    setOp(operation)
    setTarget(undefined)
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
        op === 'transfer' ? { classId: target } : undefined,
      )
      toast(labels[op] + '成功')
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
          <span className="workspace-kicker">MY ENROLLMENT</span>
          <h1>我的报名</h1>
          <p>查看报名记录，办理缴费、转班与退费。</p>
        </div>
        <Link className="button primary" to="/courses">
          浏览课程 <ChevronRight size={17} />
        </Link>
      </header>
      <div className="orders-desk">
        <aside className="orders-rail">
          <section className="orders-wallet">
            <span>
              <Wallet size={18} /> 培训报名账户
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
          <section className="orders-help">
            <h3>办理指南</h3>
            <div>
              <Clock3 size={17} />
              <p>待缴费订单将为你保留学位 48 小时。</p>
            </div>
            <div>
              <ArrowLeftRight size={17} />
              <p>符合条件的订单可在线转班。</p>
            </div>
            <div>
              <RotateCcw size={17} />
              <p>符合规则的订单可申请模拟退费。</p>
            </div>
            <Link className="text-link" to="/assistant">
              咨询报名助手 <ChevronRight size={15} />
            </Link>
          </section>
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
                        <ClipboardList size={16} /> 订单号：{o.orderNo}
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
                            <CalendarDays size={14} />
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
                        {o.canTransfer && (
                          <button className="button secondary" onClick={() => open(o, 'transfer')}>
                            <ArrowLeftRight size={15} /> 转班
                          </button>
                        )}
                        {o.canRefund && (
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
                  disabled={busy || (op === 'transfer' && !target)}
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
          {op === 'refund' && (
            <div className="notice">
              <AlertCircle size={18} /> 确认后全额模拟退款，释放学位并关闭学习档案。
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
