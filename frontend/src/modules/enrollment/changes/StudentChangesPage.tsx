import { ArrowLeftRight, ChevronLeft, Clock3, RotateCcw } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, dateTime, message, money, post } from '../../../shared/api'
import { IconTile } from '../../../shared/IconTile'
import { Empty, LoadState, Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { ChangeBadge } from './ChangeBadge'
import { changeLabels, changeStates, type OrderChange } from './types'

export function StudentChangesPage() {
  const request = useRequest(() => api<OrderChange[]>('/orders/changes'))
  const [filter, setFilter] = useState('')
  const [selected, setSelected] = useState<OrderChange>()
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  const rows = request.data || []
  async function withdraw() {
    if (!selected) return
    setBusy(true)
    try {
      await post('/orders/changes/' + selected.id + '/withdraw')
      toast('申请已撤回')
      setSelected(undefined)
      request.refresh()
    } catch (error) {
      toast(message(error), 'error')
      request.refresh()
    } finally {
      setBusy(false)
    }
  }
  return (
    <div className="change-page">
      <header className="page-heading">
        <div>
          <h1>报名变更申请</h1>
          <small className="muted">转班与退费审批记录</small>
        </div>
        <Link className="button secondary" to="/orders">
          <ChevronLeft size={16} /> 我的报名
        </Link>
      </header>
      <div className="growth-summary-grid">
        <div className="stat-card">
          <IconTile size="medium">
            <Clock3 size={20} />
          </IconTile>
          <div>
            <span>待审批</span>
            <strong>{rows.filter((r) => r.status === 'PENDING').length}</strong>
          </div>
        </div>
        <div className="stat-card">
          <IconTile size="medium">
            <ArrowLeftRight size={20} />
          </IconTile>
          <div>
            <span>转班申请</span>
            <strong>{rows.filter((r) => r.changeType === 'TRANSFER').length}</strong>
          </div>
        </div>
        <div className="stat-card">
          <IconTile size="medium">
            <RotateCcw size={20} />
          </IconTile>
          <div>
            <span>退费申请</span>
            <strong>{rows.filter((r) => r.changeType === 'REFUND').length}</strong>
          </div>
        </div>
      </div>
      <div className="pills growth-filters">
        <button className={'pill ' + (!filter ? 'selected' : '')} onClick={() => setFilter('')}>
          全部
        </button>
        {Object.entries(changeStates).map(([key, label]) => (
          <button
            className={'pill ' + (filter === key ? 'selected' : '')}
            key={key}
            onClick={() => setFilter(key)}
          >
            {label}
          </button>
        ))}
      </div>
      <LoadState {...request} retry={request.refresh}>
        <div className="change-card-list">
          {rows
            .filter((r) => !filter || r.status === filter)
            .map((row) => (
              <article className="panel change-card" key={row.id}>
                <div className="change-card-heading">
                  <IconTile size="medium">
                    {row.changeType === 'TRANSFER' ? (
                      <ArrowLeftRight size={20} />
                    ) : (
                      <RotateCcw size={20} />
                    )}
                  </IconTile>
                  <div className="grow">
                    <strong>{row.courseTitle}</strong>
                    <small>
                      {changeLabels[row.changeType]}申请 #{row.id} · {row.orderNo}
                    </small>
                  </div>
                  <ChangeBadge status={row.status} />
                </div>
                <div className="change-route">
                  <span>{row.sourceClassName}</span>
                  <span className="muted">→</span>
                  <strong>{row.targetClassName || money(row.amount) + ' 模拟退费'}</strong>
                </div>
                <p className="change-reason">
                  <span>申请原因</span>
                  {row.reason}
                </p>
                {row.reviewNote && (
                  <p className="change-reason">
                    <span>教务意见</span>
                    {row.reviewNote}
                  </p>
                )}
                <div className="change-card-footer">
                  <small>
                    {dateTime(row.createdAt)}
                    {row.reviewedAt ? ' · ' + dateTime(row.reviewedAt) : ''}
                  </small>
                  {row.status === 'PENDING' && (
                    <button className="button secondary" onClick={() => setSelected(row)}>
                      撤回申请
                    </button>
                  )}
                </div>
              </article>
            ))}
          {!rows.some((r) => !filter || r.status === filter) && (
            <div className="panel">
              <Empty title="暂无变更申请" />
            </div>
          )}
        </div>
      </LoadState>
      {selected && (
        <Modal
          title="撤回申请"
          onClose={() => setSelected(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setSelected(undefined)}>
                取消
              </button>
              <button className="button primary" disabled={busy} onClick={withdraw}>
                确认撤回
              </button>
            </>
          }
        >
          <p>
            撤回「{selected.courseTitle}」的{changeLabels[selected.changeType]}
            申请？原订单保持不变。
          </p>
        </Modal>
      )}
    </div>
  )
}
