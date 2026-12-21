import { FileText } from 'lucide-react'
import { dateTime, money } from '../../../shared/api'
import type { InvoiceView } from '../types'

export const invoiceLabels: Record<string, string> = {
  PENDING: '待开票',
  ISSUED: '已开具',
  REJECTED: '已驳回',
  VOID: '已作废',
}
export function InvoiceBadge({ status }: { status: string }) {
  return (
    <span
      className={
        'badge ' + (status === 'ISSUED' ? 'completed' : status === 'PENDING' ? 'pending' : 'ended')
      }
    >
      <span className="badge-dot" />
      {invoiceLabels[status] || status}
    </span>
  )
}
export function InvoiceDetail({ record }: { record: InvoiceView }) {
  const i = record.invoice
  return (
    <>
      <div className="modal-course">
        <span className="course-icon blue">
          <FileText size={24} />
        </span>
        <div>
          <strong>{record.courseTitle}</strong>
          <p>{record.orderNo}</p>
        </div>
        <InvoiceBadge status={i.status} />
      </div>
      <div className="key-values">
        <div>
          <span>发票抬头</span>
          <b>{i.invoiceTitle}</b>
        </div>
        <div>
          <span>抬头类型</span>
          <b>{i.titleType === 'COMPANY' ? '企业' : '个人'}</b>
        </div>
        {i.taxNo && (
          <div>
            <span>税号</span>
            <b>{i.taxNo}</b>
          </div>
        )}
        <div>
          <span>邮箱</span>
          <b>{i.email}</b>
        </div>
        <div>
          <span>开具金额</span>
          <strong className="accent">{money(i.amount)}</strong>
        </div>
        <div>
          <span>模拟发票编号</span>
          <b>{i.invoiceNo || '待审核'}</b>
        </div>
      </div>
      {i.adminNote && <div className="notice">{i.adminNote}</div>}
      <h3 className="modal-subtitle">申请动态</h3>
      <div className="timeline">
        {record.events.map((e) => (
          <div className="timeline-item" key={e.id}>
            <span className="timeline-dot">•</span>
            <div>
              <strong>{e.description}</strong>
              <small>{dateTime(e.createdAt)}</small>
            </div>
          </div>
        ))}
      </div>
    </>
  )
}
