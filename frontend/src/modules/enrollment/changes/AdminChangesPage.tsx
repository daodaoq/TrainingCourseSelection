import { useState } from 'react'
import { api, dateTime, message, money, post, query } from '../../../shared/api'
import { AdminTable } from '../../../shared/AdminTable'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { ChangeBadge } from './ChangeBadge'
import { changeLabels, changeStates, type OrderChange } from './types'

export function AdminChangesPage() {
  const [status, setStatus] = useState('PENDING')
  const [page, setPage] = useState(1)
  const [selected, setSelected] = useState<OrderChange>()
  const [decision, setDecision] = useState<'APPROVE' | 'REJECT'>('APPROVE')
  const [note, setNote] = useState('')
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  const request = useRequest(
    () => api<PageResult<OrderChange>>('/admin/order-changes' + query({ status, page, size: 20 })),
    [status, page],
  )
  const rows = request.data?.items || []
  async function review() {
    if (!selected) return
    setBusy(true)
    try {
      await post('/admin/order-changes/' + selected.id + '/review', { decision, note })
      toast(decision === 'APPROVE' ? '审批通过，业务已执行' : '申请已驳回')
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
    <>
      <PageHeader
        title="转班与退费审批"
        description="审批通过时重新校验订单、开班日期、余位及候补限制；待审批与驳回均不修改订单。"
      />
      <div className="filter-panel inline-filter">
        <select
          value={status}
          onChange={(e) => {
            setStatus(e.target.value)
            setPage(1)
          }}
        >
          <option value="">全部状态</option>
          {Object.entries(changeStates).map(([key, value]) => (
            <option key={key} value={key}>
              {value}
            </option>
          ))}
        </select>
        <span className="muted">共 {request.data?.total || 0} 条申请</span>
      </div>
      <LoadState {...request} retry={request.refresh}>
        <AdminTable
          headers={['学员 / 订单', '申请类型', '课程及班级', '申请时间', '状态', '操作']}
          count={rows.length}
        >
          {rows.map((row) => (
            <tr key={row.id}>
              <td>
                <strong>{row.studentName}</strong>
                <small>{row.orderNo}</small>
              </td>
              <td>
                {changeLabels[row.changeType]}
                <small>¥{row.amount}</small>
              </td>
              <td>
                <strong>{row.courseTitle}</strong>
                <small>
                  {row.sourceClassName}
                  {row.targetClassName ? ' → ' + row.targetClassName : ''}
                </small>
              </td>
              <td>{dateTime(row.createdAt)}</td>
              <td>
                <ChangeBadge status={row.status} />
              </td>
              <td>
                <button
                  className="button secondary"
                  onClick={() => {
                    setSelected(row)
                    setNote(row.reviewNote || '')
                    setDecision('APPROVE')
                  }}
                >
                  {row.status === 'PENDING' ? '审批' : '查看'}
                </button>
              </td>
            </tr>
          ))}
        </AdminTable>
        {request.data && <Pagination {...request.data} onChange={setPage} />}
      </LoadState>
      {selected && (
        <Modal
          title={changeLabels[selected.changeType] + '申请 #' + selected.id}
          onClose={() => {
            if (!busy) setSelected(undefined)
          }}
          footer={
            <>
              <button
                className="button secondary"
                disabled={busy}
                onClick={() => setSelected(undefined)}
              >
                关闭
              </button>
              {selected.status === 'PENDING' && (
                <button
                  className="button primary"
                  disabled={busy || (decision === 'REJECT' && !note.trim())}
                  onClick={review}
                >
                  确认{decision === 'APPROVE' ? '通过' : '驳回'}
                </button>
              )}
            </>
          }
        >
          <div className="key-values">
            <div>
              <span>学员</span>
              <b>{selected.studentName}</b>
            </div>
            <div>
              <span>课程</span>
              <b>{selected.courseTitle}</b>
            </div>
            <div>
              <span>原班级</span>
              <b>{selected.sourceClassName}</b>
            </div>
            <div>
              <span>{selected.changeType === 'TRANSFER' ? '目标班级' : '模拟退费金额'}</span>
              <b>{selected.targetClassName || money(selected.amount)}</b>
            </div>
          </div>
          <div className="attachment-section">
            <strong>申请原因</strong>
            <p className="doc-body">{selected.reason}</p>
          </div>
          {selected.status === 'PENDING' ? (
            <div className="admin-form">
              <label>
                审批决定
                <select
                  value={decision}
                  onChange={(e) => setDecision(e.target.value as 'APPROVE' | 'REJECT')}
                >
                  <option value="APPROVE">通过并执行</option>
                  <option value="REJECT">驳回申请</option>
                </select>
              </label>
              <label>
                审批意见
                <textarea
                  maxLength={500}
                  rows={4}
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                  placeholder={decision === 'REJECT' ? '必填，说明驳回原因' : '选填'}
                />
              </label>
            </div>
          ) : (
            <div className="notice">
              <ChangeBadge status={selected.status} /> {selected.reviewNote || '无补充意见'}
            </div>
          )}
        </Modal>
      )}
    </>
  )
}
