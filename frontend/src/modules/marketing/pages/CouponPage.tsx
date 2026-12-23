import { ArrowRight, Clock3, Gift, TicketPercent } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { dateTime, message, money } from '../../../shared/api'
import { Empty, LoadState, PageHeader, useToast } from '../../../shared/ui'
import { IconTile } from '../../../shared/IconTile'
import { useRequest } from '../../../shared/useRequest'
import { VoucherIllustration } from '../../../shared/illustrations/VoucherIllustration'
import { marketingApi } from '../api'
const statusLabels = { AVAILABLE: '可使用', RESERVED: '已占用', USED: '已使用', EXPIRED: '已过期' }
function amount(type: string, value: number) {
  return type === 'PERCENT' ? value + '% OFF' : money(value)
}
export function CouponPage() {
  const r = useRequest(() => Promise.all([marketingApi.campaigns(), marketingApi.coupons()])),
    toast = useToast()
  const [tab, setTab] = useState('campaigns'),
    [busy, setBusy] = useState<number>()
  const [campaigns, coupons] = r.data || [[], []]
  async function claim(id: number) {
    setBusy(id)
    try {
      await marketingApi.claim(id)
      toast('领券成功，优惠券已放入个人券包')
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(undefined)
    }
  }
  return (
    <>
      <PageHeader
        title="优惠券中心"
        description="报名确认时使用适用优惠券。创建订单时占用，缴费后使用；取消、超时或退费时，有效期内的优惠券自动返还。"
      />
      <div className="coupon-hero">
        <div>
          <h2>{coupons.filter((c) => c.status === 'AVAILABLE').length} 张可用优惠券</h2>
          <Link className="button primary" to="/courses">
            去选课 <ArrowRight size={16} />
          </Link>
        </div>
        <VoucherIllustration className="coupon-line-art" />
      </div>
      <div className="service-tabs">
        <button
          className={'service-tab ' + (tab === 'campaigns' ? 'selected' : '')}
          onClick={() => setTab('campaigns')}
        >
          <Gift size={18} /> 领券中心
        </button>
        <button
          className={'service-tab ' + (tab === 'wallet' ? 'selected' : '')}
          onClick={() => setTab('wallet')}
        >
          <TicketPercent size={18} /> 我的券包{' '}
          <span>{coupons.filter((c) => c.status === 'AVAILABLE').length}</span>
        </button>
      </div>
      <LoadState {...r} retry={r.refresh}>
        {tab === 'campaigns' ? (
          campaigns.length ? (
            <div className="coupon-grid">
              {campaigns.map(({ campaign: c, ...v }) => (
                <article className="coupon-card" key={c.id}>
                  <div className="coupon-value">
                    <strong>{amount(c.discountType, c.discountValue)}</strong>
                    <small>满 {money(c.minSpend)} 可用</small>
                  </div>
                  <div className="coupon-content">
                    <h3>{c.title}</h3>
                    <p>
                      {v.courseTitle} · {c.description}
                    </p>
                    <small>
                      <IconTile>
                        <Clock3 size={14} />
                      </IconTile>{' '}
                      截止 {dateTime(c.endAt)}
                    </small>
                    <div className="coupon-stock">
                      <span>剩余 {v.remaining} 张</span>
                      <button
                        className="button primary"
                        disabled={!v.claimable || busy === c.id}
                        onClick={() => claim(c.id)}
                      >
                        {v.alreadyClaimed ? '已领取' : busy === c.id ? '领取中' : '立即领取'}
                      </button>
                    </div>
                  </div>
                </article>
              ))}
            </div>
          ) : (
            <div className="panel">
              <Empty title="暂无活动优惠券" />
            </div>
          )
        ) : coupons.length ? (
          <div className="coupon-grid">
            {coupons.map((c) => (
              <article
                className={'coupon-card ' + (c.status !== 'AVAILABLE' ? 'inactive' : '')}
                key={c.id}
              >
                <div className="coupon-value">
                  <strong>{amount(c.discountType, c.discountValue)}</strong>
                  <small>满 {money(c.minSpend)} 可用</small>
                </div>
                <div className="coupon-content">
                  <h3>{c.title}</h3>
                  <p>适用：{c.courseTitle}</p>
                  <small>有效期至 {dateTime(c.expiresAt)}</small>
                  <div className="coupon-stock">
                    <span className={'badge ' + (c.status === 'AVAILABLE' ? 'open' : 'ended')}>
                      {statusLabels[c.status]}
                    </span>
                    {c.status === 'AVAILABLE' && (
                      <Link
                        className="button secondary"
                        to={c.courseId ? '/courses/' + c.courseId : '/courses'}
                      >
                        去使用
                      </Link>
                    )}
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="panel">
            <Empty title="券包还没有优惠券" />
          </div>
        )}
      </LoadState>
    </>
  )
}
