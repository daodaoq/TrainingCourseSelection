import { Send } from 'lucide-react'
import { useState } from 'react'
import { api, dateTime, message, query } from '../../../shared/api'
import type { Ticket } from '../../../shared/extendedTypes'
import { Empty, LoadState, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { TicketBadge } from '../../support/components/TicketBadge'
import { FilePicker } from '../../../shared/FilePicker'
import { attachmentApi, uploadAttachments } from '../../attachment/api'
import { AttachmentList } from '../../attachment/components/AttachmentList'

export function AdminTickets() {
  const [status, setStatus] = useState(''),
    [selected, setSelected] = useState<number>(),
    [nextStatus, setNextStatus] = useState('IN_PROGRESS'),
    [priority, setPriority] = useState('NORMAL'),
    [content, setContent] = useState(''),
    [files, setFiles] = useState<File[]>([]),
    [busy, setBusy] = useState(false),
    toast = useToast()
  const r = useRequest(() => api<Ticket[]>('/admin/support/tickets' + query({ status })), [status]),
    rows = r.data || [],
    ticket = rows.find((t) => t.id === selected)
  const attachmentRequest = useRequest(
    () => (ticket ? attachmentApi.ticket('/admin/attachments', ticket.id) : Promise.resolve([])),
    [ticket?.id, ticket?.messages.length, ticket?.updatedAt],
  )
  const attachments =
    attachmentRequest.loading || attachmentRequest.error ? [] : attachmentRequest.data || []
  function select(t: Ticket) {
    setSelected(t.id)
    setNextStatus(t.status === 'OPEN' ? 'IN_PROGRESS' : t.status)
    setPriority(t.priority)
    setContent('')
    setFiles([])
  }
  async function reply() {
    if (!ticket) return
    setBusy(true)
    try {
      await uploadAttachments(
        '/admin/attachments/tickets/' + ticket.id + '/reply',
        {
          content,
          status: nextStatus,
          priority,
        },
        files,
      )
      setFiles([])
      attachmentRequest.refresh()
      toast('工单已更新，学员将收到通知')
      setContent('')
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader title="咨询工单管理" />
      <div className="filter-panel inline-filter">
        <select
          value={status}
          onChange={(e) => {
            setStatus(e.target.value)
            setSelected(undefined)
          }}
        >
          <option value="">全部工单</option>
          <option value="OPEN">待处理</option>
          <option value="IN_PROGRESS">处理中</option>
          <option value="RESOLVED">已解决</option>
        </select>
        <span className="muted">共 {rows.length} 条工单</span>
      </div>
      <LoadState {...r} retry={r.refresh}>
        <div className="ticket-grid">
          <section className="panel">
            <div className="panel-heading">
              <h2>工单队列</h2>
            </div>
            {rows.length ? (
              rows.map((t) => (
                <button
                  key={t.id}
                  className={'ticket-list-item ' + (selected === t.id ? 'selected' : '')}
                  onClick={() => select(t)}
                >
                  <div>
                    <strong>{t.title}</strong>
                    <small>
                      {t.studentName} · {t.category} · #{t.id}
                    </small>
                    <small>优先级 {t.priority}</small>
                  </div>
                  <TicketBadge status={t.status} />
                </button>
              ))
            ) : (
              <Empty title="暂无工单" />
            )}
          </section>
          <section className="panel ticket-detail">
            {ticket ? (
              <>
                <div className="panel-heading">
                  <div>
                    <h2>{ticket.title}</h2>
                    <p>
                      {ticket.studentName} · {ticket.assignee || '未分派'}
                    </p>
                  </div>
                  <TicketBadge status={ticket.status} />
                </div>
                <div className="ticket-messages">
                  {ticket.messages.map((m) => (
                    <article className={'ticket-message ' + m.senderRole.toLowerCase()} key={m.id}>
                      <div>
                        <strong>{m.senderName}</strong>
                        <small>{dateTime(m.createdAt)}</small>
                      </div>
                      <p>{m.content}</p>
                      <AttachmentList
                        base="/admin/attachments"
                        files={attachments.filter((file) => file.targetId === m.id)}
                      />
                    </article>
                  ))}
                </div>
                {attachmentRequest.error && <p className="notice">{attachmentRequest.error}</p>}
                <div className="ticket-reply">
                  <div className="form-two">
                    <label className="field-label">
                      处理状态
                      <select value={nextStatus} onChange={(e) => setNextStatus(e.target.value)}>
                        <option value="OPEN">待处理</option>
                        <option value="IN_PROGRESS">处理中</option>
                        <option value="RESOLVED">已解决</option>
                      </select>
                    </label>
                    <label className="field-label">
                      优先级
                      <select value={priority} onChange={(e) => setPriority(e.target.value)}>
                        <option value="NORMAL">普通</option>
                        <option value="HIGH">高</option>
                        <option value="URGENT">紧急</option>
                      </select>
                    </label>
                  </div>
                  <textarea
                    rows={4}
                    value={content}
                    onChange={(e) => setContent(e.target.value)}
                    placeholder="输入教务回复，或仅更新工单状态…"
                    maxLength={5000}
                  />
                  <FilePicker files={files} onChange={setFiles} disabled={busy} />
                  <button className="button primary" disabled={busy} onClick={reply}>
                    <Send size={16} /> 保存处理结果
                  </button>
                </div>
              </>
            ) : (
              <Empty title="选择工单进行处理" />
            )}
          </section>
        </div>
      </LoadState>
    </>
  )
}
