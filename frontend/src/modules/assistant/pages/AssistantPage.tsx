import {
  ArrowUpRight,
  Bell,
  BookOpen,
  CalendarDays,
  CheckCircle2,
  ChevronDown,
  ClipboardCheck,
  ClipboardList,
  Database,
  FileText,
  ListOrdered,
  LoaderCircle,
  MessagesSquare,
  Pencil,
  Plus,
  RotateCcw,
  Send,
  Sparkles,
  Trash2,
  UserRound,
  Wallet,
  Wrench,
} from 'lucide-react'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import ReactMarkdown from 'react-markdown'
import { api, dateTime, message, post, put } from '../../../shared/api'
import type { ChatReply, Conversation, ConversationDetail } from '../../../shared/extendedTypes'
import type { ActionCard, Reply, Turn } from '../../../shared/types'
import { Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { useAuth } from '../../auth/context/AuthContext'
import { ChatIllustration } from '../../../shared/illustrations/ChatIllustration'

type ChatMessage = Turn & Partial<Pick<Reply, 'mode' | 'sources' | 'actions' | 'tools'>>
const suggestions = [
  { icon: BookOpen, text: '有什么适合零基础的课程？', desc: '发现学习方向' },
  { icon: CalendarDays, text: '查询 Python 开班计划与剩余学位', desc: '查看班级实时信息' },
  { icon: ClipboardList, text: '查看我的报名记录', desc: '管理报名订单' },
  { icon: Wallet, text: '帮我缴费待支付的订单', desc: '自然语言办理业务' },
  { icon: ListOrdered, text: '查看我的候补记录', desc: '候补排队与领取' },
  { icon: ClipboardCheck, text: '查看我的教学计划和作业', desc: '学习任务与证书' },
  { icon: Bell, text: '查看我的未读通知', desc: '获取最新业务动态' },
  { icon: ClipboardCheck, text: '查看我的课程评价', desc: '查看课程反馈审核状态' },
  { icon: Wallet, text: '查看我的交易流水', desc: '查看模拟账单记录' },
  { icon: RotateCcw, text: '退费政策是怎样的？', desc: '引用知识库回答' },
]

export function AssistantPage() {
  const { user } = useAuth()
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [input, setInput] = useState('')
  const [busy, setBusy] = useState(false)
  const [conversationId, setConversationId] = useState<number>()
  const [actionState, setActionState] = useState<Record<string, 'loading' | 'done' | 'failed'>>({})
  const [deleting, setDeleting] = useState<Conversation>()
  const [renaming, setRenaming] = useState<Conversation>()
  const [title, setTitle] = useState('')
  const scroll = useRef<HTMLDivElement>(null)
  const toast = useToast()
  const workspace = useRequest(() =>
    api<{ status: { modelEnabled: boolean; toolCount: number }; conversations: Conversation[] }>(
      '/assistant/workspace',
    ),
  )
  const history = { ...workspace, data: workspace.data?.conversations }
  const model = workspace.data?.status.modelEnabled || false
  useEffect(() => {
    scroll.current?.scrollTo({ top: scroll.current.scrollHeight, behavior: 'smooth' })
  }, [messages, busy])

  function newChat() {
    if (busy) return
    setConversationId(undefined)
    setMessages([])
    setInput('')
  }

  async function load(id: number) {
    if (busy) return
    setBusy(true)
    try {
      const detail = await api<ConversationDetail>('/assistant/conversations/' + id)
      setConversationId(id)
      setMessages(
        detail.messages.map((m) => ({
          role: m.role,
          content: m.content,
          mode: m.reply?.mode,
          sources: m.reply?.sources,
          actions: m.reply?.actions,
          tools: m.reply?.tools,
        })),
      )
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }

  async function send(text: string) {
    const q = text.trim()
    if (!q || busy) return
    setMessages((m) => [...m, { role: 'user', content: q }])
    setInput('')
    setBusy(true)
    try {
      const reply = await post<ChatReply>('/assistant/chat', { message: q, conversationId })
      setConversationId(reply.conversationId)
      setMessages((m) => [...m, { role: 'assistant', content: reply.answer, ...reply }])
      history.refresh()
    } catch (e) {
      setMessages((m) => [...m, { role: 'assistant', content: '暂时无法连接助手：' + message(e) }])
    } finally {
      setBusy(false)
    }
  }

  async function confirm(card: ActionCard) {
    if (actionState[card.token]) return
    setActionState((s) => ({ ...s, [card.token]: 'loading' }))
    try {
      await post('/assistant/confirm', { token: card.token, conversationId })
      setActionState((s) => ({ ...s, [card.token]: 'done' }))
      toast('操作已成功办理')
      setMessages((m) => [
        ...m,
        {
          role: 'assistant',
          content:
            '✅ **' +
            card.label.replace('确认', '') +
            '成功。**\n\n' +
            card.description +
            '\n\n你可以前往相应业务页面查看结果。',
        },
      ])
      window.dispatchEvent(new Event('xuetu-notification-change'))
    } catch (e) {
      setActionState((s) => ({ ...s, [card.token]: 'failed' }))
      toast(message(e), 'error')
      setMessages((m) => [
        ...m,
        { role: 'assistant', content: '操作未完成：' + message(e) + '。可以重新向我发起请求。' },
      ])
    }
  }

  async function removeHistory() {
    if (!deleting) return
    try {
      await api('/assistant/conversations/' + deleting.id, { method: 'DELETE' })
      if (conversationId === deleting.id) newChat()
      setDeleting(undefined)
      history.refresh()
      toast('会话已删除')
    } catch (e) {
      toast(message(e), 'error')
    }
  }

  async function rename() {
    if (!renaming || !title.trim()) return
    try {
      await put('/assistant/conversations/' + renaming.id, { title })
      setRenaming(undefined)
      history.refresh()
      toast('会话标题已更新')
    } catch (e) {
      toast(message(e), 'error')
    }
  }

  function submit(e: FormEvent) {
    e.preventDefault()
    void send(input)
  }

  return (
    <div className="assistant-page">
      <div className="page-heading assistant-heading">
        <div>
          <h1>AI 报名助手</h1>
          <p>职业培训咨询、候补、报名、教学任务、服务工单及知识检索。</p>
        </div>
        <button className="button secondary" disabled={busy} onClick={newChat}>
          <Plus size={17} /> 新对话
        </button>
      </div>
      <div className="ai-workspace">
        <aside className="conversation-sidebar">
          <div className="conversation-heading">
            <MessagesSquare size={18} />
            <strong>历史会话</strong>
            <button className="icon-button" title="新对话" onClick={newChat} disabled={busy}>
              <Plus size={18} />
            </button>
          </div>
          <div className="conversation-list">
            {history.data?.length ? (
              history.data.map((c) => (
                <div
                  className={'conversation-item ' + (c.id === conversationId ? 'selected' : '')}
                  key={c.id}
                >
                  <button className="conversation-title" onClick={() => load(c.id)} disabled={busy}>
                    <strong>{c.title}</strong>
                    <small>{dateTime(c.updatedAt)}</small>
                  </button>
                  <button
                    className="icon-button"
                    title="修改标题"
                    disabled={busy}
                    onClick={() => {
                      setRenaming(c)
                      setTitle(c.title)
                    }}
                  >
                    <Pencil size={14} />
                  </button>
                  <button
                    className="icon-button danger"
                    title="删除会话"
                    disabled={busy}
                    onClick={() => setDeleting(c)}
                  >
                    <Trash2 size={14} />
                  </button>
                </div>
              ))
            ) : (
              <p className="conversation-empty">新对话会保存在你的账号下。</p>
            )}
          </div>
        </aside>
        <div className="chat-panel">
          <header className="chat-header">
            <div className="chat-brand">
              <span className="chat-logo">
                <Sparkles size={23} />
              </span>
              <div>
                <strong>学途 AI 助手</strong>
                <small>
                  <span className="online-dot" /> {model ? 'DeepSeek 已配置' : '本地演示模式'} · RAG
                  知识增强 · {workspace.data?.status.toolCount || 50} 个工具
                </small>
              </div>
            </div>
            <span className="chat-security">
              <CheckCircle2 size={15} /> 操作需本人确认
            </span>
          </header>
          <div className="chat-scroll" ref={scroll}>
            {!messages.length ? (
              <div className="chat-welcome">
                <div className="assistant-welcome-art">
                  <ChatIllustration />
                </div>
                <h2>你好，{user?.displayName}！我是学途 AI 助手。</h2>
                <p>从课程咨询到课时签到、工单办理，一句话就能开始。</p>
                <div className="suggestions">
                  {suggestions.map((s) => (
                    <button key={s.text} onClick={() => send(s.text)}>
                      <span className="suggestion-icon">
                        <s.icon size={20} />
                      </span>
                      <div>
                        <strong>{s.text}</strong>
                        <small>{s.desc}</small>
                      </div>
                      <ArrowUpRight size={15} />
                    </button>
                  ))}
                </div>
              </div>
            ) : (
              <div className="messages">
                {messages.map((m, i) => (
                  <div className={'chat-message ' + m.role} key={i}>
                    <span className={'message-avatar ' + m.role}>
                      {m.role === 'assistant' ? <Sparkles size={19} /> : <UserRound size={18} />}
                    </span>
                    <div className="message-content">
                      <div className="message-author">
                        {m.role === 'assistant' ? '学途 AI 助手' : user?.displayName}
                        {m.mode && <span>{m.mode === 'deepseek' ? 'DeepSeek' : '本地助手'}</span>}
                      </div>
                      <div className="message-bubble">
                        {m.role === 'assistant' ? (
                          <ReactMarkdown>{m.content}</ReactMarkdown>
                        ) : (
                          m.content
                        )}
                      </div>
                      {!!m.tools?.length && (
                        <div className="tool-tags">
                          <Wrench size={14} />
                          {m.tools.map((t) => (
                            <span key={t}>{t}</span>
                          ))}
                        </div>
                      )}
                      {m.actions?.map((c) => (
                        <div className="action-card" key={c.token}>
                          <div>
                            <strong>{c.label}</strong>
                            <p>{c.description}</p>
                          </div>
                          <button
                            className="button primary"
                            disabled={!!actionState[c.token]}
                            onClick={() => confirm(c)}
                          >
                            {actionState[c.token] === 'done'
                              ? '已办理'
                              : actionState[c.token] === 'loading'
                                ? '处理中'
                                : actionState[c.token] === 'failed'
                                  ? '已失效'
                                  : c.label}
                          </button>
                        </div>
                      ))}
                      {!!m.sources?.length && (
                        <details className="source-details">
                          <summary>
                            <Database size={15} /> 知识来源 · {m.sources.length} 条检索结果{' '}
                            <ChevronDown size={15} />
                          </summary>
                          {m.sources.map((h, j) => (
                            <div className="source-snippet" key={j}>
                              <div>
                                <FileText size={15} />
                                <strong>{h.title}</strong>
                                <small>{h.source}</small>
                              </div>
                              <p>{h.text}</p>
                            </div>
                          ))}
                        </details>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
            {busy && (
              <div className="typing">
                <LoaderCircle className="spin" size={18} /> 正在查询资料和处理请求…
              </div>
            )}
          </div>
          <form className="chat-compose" onSubmit={submit}>
            <div className="composer">
              <textarea
                rows={2}
                placeholder="例如：帮我候补班级 114，查看我的作业…"
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) {
                    e.preventDefault()
                    void send(input)
                  }
                }}
                maxLength={1500}
              />
              <button
                type="submit"
                className="send-button"
                disabled={!input.trim() || busy}
                aria-label="发送消息"
              >
                <Send size={21} />
              </button>
            </div>
            <p>AI 回答可能存在误差，实际业务信息以系统数据为准。会话仅本人可访问。</p>
          </form>
        </div>
      </div>
      {deleting && (
        <Modal
          title="删除会话"
          onClose={() => setDeleting(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setDeleting(undefined)}>
                取消
              </button>
              <button className="button danger-button" onClick={removeHistory}>
                删除
              </button>
            </>
          }
        >
          <p>确认删除「{deleting.title}」及其聊天记录？</p>
        </Modal>
      )}
      {renaming && (
        <Modal
          title="修改会话标题"
          onClose={() => setRenaming(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setRenaming(undefined)}>
                取消
              </button>
              <button className="button primary" onClick={rename}>
                保存
              </button>
            </>
          }
        >
          <label className="field-label">
            会话标题
            <input value={title} onChange={(e) => setTitle(e.target.value)} maxLength={120} />
          </label>
        </Modal>
      )}
    </div>
  )
}
