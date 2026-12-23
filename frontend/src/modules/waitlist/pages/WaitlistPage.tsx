import { HeadingWithHelp } from '../../../shared/HelpTip'
import { ArrowRight, Clock3, ListOrdered, Users } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, dateTime, message, post } from '../../../shared/api'
import type { WaitlistEntry } from '../../../shared/extendedTypes'
import { Badge, Empty, LoadState, Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
export function WaitlistPage() {
  const r = useRequest(() => api<WaitlistEntry[]>('/waitlist')),
    toast = useToast(),
    navigate = useNavigate()
  const [selected, setSelected] = useState<{ entry: WaitlistEntry; action: 'claim' | 'cancel' }>(),
    [busy, setBusy] = useState(false)
  async function confirm() {
    if (!selected) return
    setBusy(true)
    try {
      await post('/waitlist/' + selected.entry.id + '/' + selected.action)
      toast(selected.action === 'claim' ? '学位领取成功，请完成缴费' : '候补已取消')
      setSelected(undefined)
      r.refresh()
      if (selected.action === 'claim') navigate('/orders')
    } catch (e) {
      toast(message(e), 'error')
      r.refresh()
    } finally {
      setBusy(false)
    }
  }
  const entries = r.data || [],
    active = entries.filter((e) => ['WAITING', 'OFFERED'].includes(e.status)).length,
    offered = entries.filter((e) => e.status === 'OFFERED').length
  return (
    <div className="queue-space">
      <header className="queue-heading">
        <div>
          <HeadingWithHelp
            as="h1"
            label="候补规则"
            help="按加入时间顺序排队。有学位后会收到站内通知，领取资格保留 24 小时；领取后生成待缴费订单。"
          >
            候补中心
          </HeadingWithHelp>
        </div>
        <Link className="button secondary" to="/classes">
          查看开班计划 <ArrowRight size={16} />
        </Link>
      </header>
      <div className="queue-overview">
        <div className="queue-counts">
          <div>
            <span>候补记录</span>
            <strong>{entries.length}</strong>
          </div>
          <div>
            <span>有效候补</span>
            <strong>{active}</strong>
          </div>
          <div>
            <span>待领取</span>
            <strong>{offered}</strong>
          </div>
        </div>
      </div>
      <div className="section-heading">
        <div>
          <h2>我的候补记录</h2>
        </div>
        <button className="button secondary" onClick={r.refresh}>
          刷新状态
        </button>
      </div>
      <LoadState {...r} retry={r.refresh}>
        {entries.length ? (
          <div className="orders-list">
            {entries.map((e) => (
              <article
                className={
                  'order-card queue-entry ' + (e.status === 'OFFERED' ? 'offered-entry' : '')
                }
                key={e.id}
              >
                <div className="order-top">
                  <span>
                    <ListOrdered size={16} /> 候补编号 #{e.id}
                  </span>
                  <span>{dateTime(e.createdAt)}</span>
                  <Badge status={e.status} />
                </div>
                <div className="order-main">
                  <div>
                    <h3>{e.className}</h3>
                    <p className="muted">
                      {e.courseTitle} · 班级 #{e.classId}
                    </p>
                    {e.position > 0 && (
                      <p className="queue-rank">
                        <Users size={16} /> 当前顺位 <strong>{e.position}</strong>，班级剩余{' '}
                        {e.remaining} 席
                      </p>
                    )}
                  </div>
                  {e.expiresAt && e.status === 'OFFERED' && (
                    <div className="expiry-block">
                      <Clock3 size={17} />
                      <div>
                        <strong>领取截止</strong>
                        <small>{dateTime(e.expiresAt)}</small>
                      </div>
                    </div>
                  )}
                </div>
                <div className="order-bottom">
                  <div className="button-group">
                    {['WAITING', 'OFFERED'].includes(e.status) && (
                      <button
                        className="button secondary"
                        onClick={() => setSelected({ entry: e, action: 'cancel' })}
                      >
                        取消候补
                      </button>
                    )}
                    {e.status === 'OFFERED' && (
                      <button
                        className="button primary"
                        onClick={() => setSelected({ entry: e, action: 'claim' })}
                      >
                        领取学位
                      </button>
                    )}
                    {e.status === 'FULFILLED' && (
                      <Link className="button secondary" to="/orders">
                        查看订单
                      </Link>
                    )}
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="panel">
            <Empty title="暂无候补记录" />
          </div>
        )}
      </LoadState>
      {selected && (
        <Modal
          title={selected.action === 'claim' ? '确认领取学位' : '确认取消候补'}
          onClose={() => setSelected(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setSelected(undefined)}>
                返回
              </button>
              <button className="button primary" disabled={busy} onClick={confirm}>
                确认
              </button>
            </>
          }
        >
          <h3>{selected.entry.className}</h3>
          <p className="notice">
            {selected.action === 'claim'
              ? '领取后将创建待缴费报名订单。'
              : '取消后将失去当前候补优先资格。'}
          </p>
        </Modal>
      )}
    </div>
  )
}
