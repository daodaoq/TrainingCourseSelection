import { ArrowRight, CalendarDays, Clock3, MapPin, UserRound, Users } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, date, message, money, post, query } from '../../../shared/api'
import type { Order, TrainingClass } from '../../../shared/types'
import { Badge, CourseIcon, Empty, Modal, useToast } from '../../../shared/ui'
import { IconTile } from '../../../shared/IconTile'
import { marketingApi } from '../../marketing/api'
import type { Coupon, PriceQuote } from '../../marketing/types'

export function ClassCardList({
  classes,
  refresh,
  variant = 'default',
}: {
  classes: TrainingClass[]
  refresh: () => void
  variant?: 'default' | 'schedule'
}) {
  const [chosen, setChosen] = useState<TrainingClass>(),
    [busy, setBusy] = useState(false),
    [eligibility, setEligibility] = useState<{ eligible: boolean; reason: string }>(),
    [checking, setChecking] = useState(false),
    [coupons, setCoupons] = useState<Coupon[]>([]),
    [couponId, setCouponId] = useState<number>(),
    [pricing, setPricing] = useState<PriceQuote>()
  const toast = useToast(),
    navigate = useNavigate()
  async function joinWait(c: TrainingClass) {
    try {
      await post('/waitlist/classes/' + c.id)
      toast('候补已加入，释放学位后会发通知')
      navigate('/waitlist')
    } catch (e) {
      toast(message(e), 'error')
    }
  }
  async function select(c: TrainingClass) {
    setChosen(c)
    setEligibility(undefined)
    setCouponId(undefined)
    setPricing(undefined)
    setCoupons([])
    setChecking(true)
    try {
      const [checkout, available] = await Promise.all([
        api<{ eligibility: { eligible: boolean; reason: string }; pricing: PriceQuote }>(
          '/orders/checkout/' + c.id,
        ),
        marketingApi.eligible(c.courseId),
      ])
      setEligibility(checkout.eligibility)
      setPricing(checkout.pricing)
      setCoupons(available)
    } catch (e) {
      setEligibility({ eligible: false, reason: message(e) })
    } finally {
      setChecking(false)
    }
  }
  async function chooseCoupon(id: number | undefined) {
    if (!chosen) return
    setChecking(true)
    try {
      const checkout = await api<{
        eligibility: { eligible: boolean; reason: string }
        pricing: PriceQuote
      }>('/orders/checkout/' + chosen.id + query({ couponId: id }))
      setPricing(checkout.pricing)
      setEligibility(checkout.eligibility)
      setCouponId(id)
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setChecking(false)
    }
  }
  async function enroll() {
    if (!chosen) return
    setBusy(true)
    try {
      await post<Order>('/orders', { classId: chosen.id, couponId })
      setChosen(undefined)
      toast('报名成功，已预留学位')
      refresh()
      navigate('/orders')
    } catch (e) {
      toast(message(e), 'error')
      refresh()
    } finally {
      setBusy(false)
    }
  }
  if (!classes.length)
    return (
      <div className="panel">
        <Empty title="暂无符合条件的班级" />
      </div>
    )
  return (
    <>
      <div className={'class-list ' + (variant === 'schedule' ? 'schedule-timeline' : '')}>
        {classes.map((c) => (
          <div className={variant === 'schedule' ? 'schedule-row' : 'class-row'} key={c.id}>
            {variant === 'schedule' && (
              <time className="schedule-date-marker date-tile" dateTime={c.startDate}>
                <strong>{date(c.startDate).slice(8, 10)}</strong>
                <small>{date(c.startDate).slice(5, 7)} 月</small>
                <span>{date(c.startDate).slice(0, 4)}</span>
              </time>
            )}
            <article className="class-card">
              <div className="class-title">
                <CourseIcon icon={c.icon} color={c.color} />
                <div>
                  <div className="class-name">
                    <h3>{c.name}</h3>
                    <Badge status={c.status} />
                  </div>
                  <Link to={'/courses/' + c.courseId}>{c.courseTitle}</Link>
                </div>
              </div>
              <div className="class-meta">
                <span>
                  <IconTile>
                    <CalendarDays size={14} />
                  </IconTile>
                  {date(c.startDate)} — {date(c.endDate)}
                </span>
                <span>
                  <IconTile>
                    <Clock3 size={14} />
                  </IconTile>
                  {c.schedule}
                </span>
                <span>
                  <IconTile>
                    <UserRound size={14} />
                  </IconTile>
                  {c.instructor} · {c.format}
                </span>
                <span>
                  <IconTile>
                    <MapPin size={14} />
                  </IconTile>
                  {c.location}
                </span>
              </div>
              <div className="seat-info">
                <div className="seat-label">
                  <IconTile tone="green">
                    <Users size={14} />
                  </IconTile>
                  <strong>剩余 {c.remaining} 席</strong>
                  <span>/ {c.capacity}</span>
                </div>
                <div className="progress-track seat-track">
                  <div style={{ width: (c.taken / c.capacity) * 100 + '%' }} />
                </div>
                <span className="muted">{c.taken} 人已占位</span>
              </div>
              <div className="class-price">
                <strong>{money(c.price)}</strong>
                {c.status === 'FULL' ? (
                  <button className="button secondary" onClick={() => joinWait(c)}>
                    加入候补
                    <ArrowRight size={15} />
                  </button>
                ) : (
                  <button
                    className="button primary"
                    disabled={c.status !== 'OPEN'}
                    onClick={() => select(c)}
                  >
                    {c.status === 'OPEN' ? '立即报名' : '不可报名'}
                    <ArrowRight size={15} />
                  </button>
                )}
              </div>
            </article>
          </div>
        ))}
      </div>
      {chosen && (
        <Modal
          title="确认报名信息"
          onClose={() => {
            if (!busy) setChosen(undefined)
          }}
          footer={
            <>
              <button
                className="button secondary"
                onClick={() => setChosen(undefined)}
                disabled={busy}
              >
                再看看
              </button>
              {eligibility?.reason.includes('候补') && (
                <button className="button secondary" onClick={() => joinWait(chosen)}>
                  加入候补
                </button>
              )}
              <button
                className="button primary"
                disabled={busy || checking || !eligibility?.eligible}
                onClick={enroll}
              >
                {busy ? '处理中…' : '确认报名'}
              </button>
            </>
          }
        >
          <div className="modal-course">
            <CourseIcon icon={chosen.icon} color={chosen.color} />
            <div>
              <strong>{chosen.courseTitle}</strong>
              <p>{chosen.name}</p>
            </div>
          </div>
          <div className="key-values">
            <div>
              <span>开班日期</span>
              <b>{chosen.startDate}</b>
            </div>
            <div>
              <span>授课时间</span>
              <b>{chosen.schedule}</b>
            </div>
            <div>
              <span>剩余学位</span>
              <b>{chosen.remaining} 席</b>
            </div>
            <div>
              <span>原价</span>
              <b>{money(chosen.price)}</b>
            </div>
          </div>
          <label className="field-label">
            优惠券
            <select
              value={couponId || ''}
              onChange={(e) => chooseCoupon(e.target.value ? +e.target.value : undefined)}
              disabled={checking || !eligibility?.eligible}
            >
              <option value="">不使用优惠券</option>
              {coupons.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.title} ·{' '}
                  {c.discountType === 'FIXED' ? money(c.discountValue) : c.discountValue + '% 优惠'}
                </option>
              ))}
            </select>
          </label>
          <div className="pricing-summary">
            <span>优惠抵扣</span>
            <b>- {money(pricing?.discountAmount || 0)}</b>
            <span>应缴金额</span>
            <strong>{money(pricing?.payableAmount ?? chosen.price)}</strong>
          </div>
          <div className={eligibility?.eligible ? 'notice success' : 'notice'}>
            {checking
              ? '正在检查报名资格…'
              : eligibility?.reason || '确认后生成待缴费订单并预留学位。'}
          </div>
        </Modal>
      )}
    </>
  )
}
