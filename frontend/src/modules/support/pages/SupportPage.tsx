import { Bell, CheckCheck, Heart, MessagesSquare, Plus, Send, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { api, dateTime, message, post } from '../../../shared/api'
import type { Favorite, Notice, Ticket } from '../../../shared/extendedTypes'
import type { Order } from '../../../shared/types'
import { CourseCard, Empty, LoadState, Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { FilePicker } from '../../../shared/FilePicker'
import { attachmentApi, uploadAttachments } from '../../attachment/api'
import { AttachmentList } from '../../attachment/components/AttachmentList'
import { TicketBadge } from '../components/TicketBadge'
import { ChatIllustration } from '../../../shared/illustrations/ChatIllustration'

export function SupportPage() {
  const [params, setParams] = useSearchParams(),
    tab = params.get('tab') || 'tickets',
    toast = useToast()
  const r = useRequest(() =>
    api<{
      favorites: Favorite[]
      tickets: Ticket[]
      notifications: Notice[]
      orders: Order[]
      openTickets: number
      unreadNotifications: number
    }>('/support/overview'),
  )
  const [newTicket, setNewTicket] = useState(false),
    [title, setTitle] = useState(''),
    [category, setCategory] = useState('课程咨询'),
    [content, setContent] = useState(''),
    [orderId, setOrderId] = useState(''),
    [selected, setSelected] = useState<number>(),
    [reply, setReply] = useState(''),
    [createFiles, setCreateFiles] = useState<File[]>([]),
    [replyFiles, setReplyFiles] = useState<File[]>([]),
    [busy, setBusy] = useState(false)
  const favorites = r.data?.favorites || []
  const tickets = r.data?.tickets || []
  const notices = r.data?.notifications || []
  const orders = r.data?.orders || []
  const ticket = tickets.find((t) => t.id === selected)
  const attachmentRequest = useRequest(
    () => (ticket ? attachmentApi.ticket('/attachments', ticket.id) : Promise.resolve([])),
    [ticket?.id, ticket?.messages.length, ticket?.updatedAt],
  )
  const attachments =
    attachmentRequest.loading || attachmentRequest.error ? [] : attachmentRequest.data || []
  async function create() {
    setBusy(true)
    try {
      const created = await uploadAttachments<Ticket>(
        '/attachments/tickets',
        {
          title,
          category,
          content,
          orderId: orderId ? +orderId : undefined,
        },
        createFiles,
      )
      setSelected(created.id)
      setCreateFiles([])
      setReplyFiles([])
      setReply('')
      setNewTicket(false)
      setTitle('')
      setContent('')
      setOrderId('')
      r.refresh()
      toast('工单已提交')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function sendReply() {
    if (!ticket || (!reply.trim() && !replyFiles.length)) return
    setBusy(true)
    try {
      await uploadAttachments(
        '/attachments/tickets/' + ticket.id + '/reply',
        { content: reply },
        replyFiles,
      )
      setReplyFiles([])
      attachmentRequest.refresh()
      setReply('')
      r.refresh()
      toast('回复已发送')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function mark(id?: number) {
    try {
      await post(id ? '/support/notifications/' + id + '/read' : '/support/notifications/read-all')
      r.refresh()
      window.dispatchEvent(new Event('xuetu-notification-change'))
    } catch (e) {
      toast(message(e), 'error')
    }
  }
  async function remove(courseId: number) {
    try {
      await api('/support/favorites/' + courseId, { method: 'DELETE' })
      r.refresh()
      toast('收藏已移除')
    } catch (e) {
      toast(message(e), 'error')
    }
  }
  const tabs = [
    ['tickets', '咨询工单', MessagesSquare],
    ['notifications', '站内通知', Bell],
    ['favorites', '课程收藏', Heart],
  ] as const
  return (
    <div className="support-space">
      <header className="support-space-heading">
        <div>
          <h1>学员服务中心</h1>
        </div>
        <button className="button primary" onClick={() => setNewTicket(true)}>
          <Plus size={18} /> 提交咨询
        </button>
      </header>
      <div className="support-workspace">
        <aside className="support-navigation">
          <div className="support-nav-label">服务导航</div>
          <div className="service-tabs">
            {tabs.map(([key, label, Icon]) => (
              <button
                key={key}
                className={'service-tab ' + (tab === key ? 'selected' : '')}
                onClick={() => setParams({ tab: key })}
              >
                <Icon size={19} />
                {label}
                {key === 'notifications' && !!r.data?.unreadNotifications && (
                  <span>{r.data.unreadNotifications}</span>
                )}
                {key === 'tickets' && !!r.data?.openTickets && <span>{r.data.openTickets}</span>}
              </button>
            ))}
          </div>
          <div className="support-aside-art">
            <ChatIllustration />

            <Link className="button secondary" to="/assistant">
              咨询 AI 助手
            </Link>
          </div>
        </aside>
        <div className="support-workspace-content">
          <LoadState {...r} retry={r.refresh}>
            {tab === 'favorites' ? (
              favorites.length ? (
                <div className="course-grid">
                  {favorites.map((f) => (
                    <div className="favorite-wrapper" key={f.id}>
                      <CourseCard course={f.course} />
                      <button
                        className="icon-button danger favorite-remove"
                        title="移除收藏"
                        onClick={() => remove(f.course.id)}
                      >
                        <Trash2 size={16} />
                      </button>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="panel">
                  <Empty title="暂无收藏课程" />
                  <div className="center-action">
                    <Link className="button primary" to="/courses">
                      发现好课程
                    </Link>
                  </div>
                </div>
              )
            ) : tab === 'notifications' ? (
              <section className="panel">
                <div className="panel-heading">
                  <div>
                    <h2>站内通知</h2>
                  </div>
                  <button className="button secondary" onClick={() => mark()}>
                    <CheckCheck size={17} /> 全部已读
                  </button>
                </div>
                {notices.length ? (
                  notices.map((n) => (
                    <div className={'notice-row ' + (!n.readAt ? 'unread' : '')} key={n.id}>
                      <span className="notice-icon">
                        <Bell size={20} />
                      </span>
                      <div className="grow">
                        <strong>
                          {n.title}
                          {!n.readAt && <span className="unread-dot" />}
                        </strong>
                        <p>{n.content}</p>
                        <small>{dateTime(n.createdAt)}</small>
                      </div>
                      <div className="button-group">
                        {!n.readAt && (
                          <button className="button text" onClick={() => mark(n.id)}>
                            标为已读
                          </button>
                        )}
                        <Link className="button secondary" to={n.link} onClick={() => mark(n.id)}>
                          查看
                        </Link>
                      </div>
                    </div>
                  ))
                ) : (
                  <Empty title="暂无通知" />
                )}
              </section>
            ) : (
              <div className="ticket-grid">
                <section className="panel">
                  <div className="panel-heading">
                    <div>
                      <h2>我的咨询工单</h2>
                      <p>共 {tickets.length} 条服务记录</p>
                    </div>
                  </div>
                  {tickets.length ? (
                    tickets.map((t) => (
                      <button
                        className={'ticket-list-item ' + (selected === t.id ? 'selected' : '')}
                        key={t.id}
                        onClick={() => {
                          setSelected(t.id)
                          setReply('')
                          setReplyFiles([])
                        }}
                      >
                        <div>
                          <strong>{t.title}</strong>
                          <small>
                            工单 #{t.id} · {t.category} · {dateTime(t.updatedAt)}
                          </small>
                        </div>
                        <TicketBadge status={t.status} />
                      </button>
                    ))
                  ) : (
                    <Empty title="暂无咨询工单" />
                  )}
                </section>
                <section className="panel ticket-detail">
                  {ticket ? (
                    <>
                      <div className="panel-heading">
                        <div>
                          <h2>{ticket.title}</h2>
                          <p>
                            工单 #{ticket.id} · {ticket.assignee || '待教务接单'}
                          </p>
                        </div>
                        <TicketBadge status={ticket.status} />
                      </div>
                      <div className="ticket-messages">
                        {ticket.messages.map((m) => (
                          <article
                            className={'ticket-message ' + m.senderRole.toLowerCase()}
                            key={m.id}
                          >
                            <div>
                              <strong>{m.senderName}</strong>
                              <small>{dateTime(m.createdAt)}</small>
                            </div>
                            <p>{m.content}</p>
                            <AttachmentList
                              base="/attachments"
                              files={attachments.filter((file) => file.targetId === m.id)}
                            />
                          </article>
                        ))}
                      </div>
                      {attachmentRequest.error && (
                        <p className="notice">{attachmentRequest.error}</p>
                      )}
                      <div className="ticket-reply">
                        <textarea
                          rows={3}
                          value={reply}
                          onChange={(e) => setReply(e.target.value)}
                          placeholder={
                            ticket.status === 'RESOLVED'
                              ? '继续回复将重新打开咨询工单…'
                              : '补充问题或回复教务老师…'
                          }
                          maxLength={5000}
                        />
                        <FilePicker files={replyFiles} onChange={setReplyFiles} disabled={busy} />
                        <button
                          className="button primary"
                          disabled={busy || (!reply.trim() && !replyFiles.length)}
                          onClick={sendReply}
                        >
                          <Send size={16} /> 发送回复
                        </button>
                      </div>
                    </>
                  ) : (
                    <Empty title="选择一条工单查看对话" detail="教务老师会在工单中回复你的问题。" />
                  )}
                </section>
              </div>
            )}
          </LoadState>
        </div>
      </div>
      {newTicket && (
        <Modal
          title="提交咨询工单"
          onClose={() => setNewTicket(false)}
          footer={
            <>
              <button className="button secondary" onClick={() => setNewTicket(false)}>
                取消
              </button>
              <button
                className="button primary"
                disabled={busy || !title.trim() || (!content.trim() && !createFiles.length)}
                onClick={create}
              >
                提交工单
              </button>
            </>
          }
        >
          <label className="field-label">
            工单标题
            <input
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              maxLength={160}
              placeholder="简要描述咨询问题"
            />
          </label>
          <label className="field-label">
            咨询类别
            <select value={category} onChange={(e) => setCategory(e.target.value)}>
              {['课程咨询', '报名订单', '教学服务', '账户问题', '其他'].map((c) => (
                <option key={c}>{c}</option>
              ))}
            </select>
          </label>
          <label className="field-label">
            关联报名订单（选填）
            <select value={orderId} onChange={(e) => setOrderId(e.target.value)}>
              <option value="">不关联</option>
              {orders.map((o) => (
                <option key={o.id} value={o.id}>
                  {o.courseTitle} · {o.orderNo}
                </option>
              ))}
            </select>
          </label>
          <label className="field-label">
            咨询内容
            <textarea
              rows={6}
              value={content}
              onChange={(e) => setContent(e.target.value)}
              maxLength={5000}
              placeholder="请描述你遇到的问题"
            />
          </label>
          <FilePicker files={createFiles} onChange={setCreateFiles} disabled={busy} />
        </Modal>
      )}
    </div>
  )
}
