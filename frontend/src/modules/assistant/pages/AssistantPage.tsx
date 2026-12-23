import { HeadingWithHelp } from '../../../shared/HelpTip'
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
import { AssistantToolList } from '../components/AssistantToolList'

type ChatMessage = Turn & Partial<Pick<Reply, 'mode' | 'sources' | 'actions' | 'tools'>>
const studentSuggestions = [
  { icon: BookOpen, text: '有什么适合零基础的课程？' },
  { icon: CalendarDays, text: '查询 Python 开班计划与剩余学位' },
  { icon: ClipboardList, text: '查看我的报名记录' },
  { icon: Wallet, text: '帮我缴费待支付的订单' },
  { icon: ListOrdered, text: '查看我的候补记录' },
  { icon: ClipboardCheck, text: '查看我的教学计划和作业' },
  { icon: Bell, text: '查看我的未读通知' },
  { icon: ClipboardCheck, text: '查看我的课程评价' },
  { icon: Wallet, text: '查看我的交易流水' },
  { icon: RotateCcw, text: '退费政策是怎样的？' },
  { icon: FileText, text: '查看我已报名的课程资源' },
  { icon: Sparkles, text: '帮我制定 Python 学习规划，每周 6 小时' },
  { icon: Bell, text: '查看我的学习预警' },
]

const adminSuggestions = [
  { icon: ClipboardList, text: '查看教务经营概览' },
  { icon: Wallet, text: '查询模拟财务汇总' },
  { icon: CalendarDays, text: '查看所有班级的余位和开班计划' },
  { icon: UserRound, text: '查看讲师分配情况' },
  { icon: ClipboardCheck, text: '查看试卷状态及考试人数' },
  { icon: FileText, text: '查看课程资源与发布状态' },
  { icon: ClipboardList, text: '查看待审批的转班退费申请' },
  { icon: Database, text: '查看运营数据分析' },
]
const teacherSuggestions = [
  { icon: BookOpen, text: '查看我的授课班级' },
  { icon: ClipboardCheck, text: '查看我的待批改作业统计' },
  { icon: CalendarDays, text: '查看我的教学工作台概览' },
  { icon: FileText, text: '查看班级课程资源' },
  { icon: Sparkles, text: '怎样布置课时作业？' },
  { icon: Bell, text: '查看我的班级学习预警' },
]
export function AssistantPage() {
  const { user } = useAuth()
  const role = user?.role || 'STUDENT'
  const endpoint =
    (role === 'ADMIN' ? '/admin' : role === 'TEACHER' ? '/teacher' : '') + '/assistant'
  const pageTitle =
    role === 'ADMIN' ? 'AI 教务助手' : role === 'TEACHER' ? 'AI 教学助手' : 'AI 报名助手'
  const suggestions =
    role === 'ADMIN'
      ? adminSuggestions
      : role === 'TEACHER'
        ? teacherSuggestions
        : studentSuggestions
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [input, setInput] = useState('')
  const [showTools, setShowTools] = useState(false)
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
      endpoint + '/workspace',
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
      const detail = await api<ConversationDetail>(endpoint + '/conversations/' + id)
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
      const reply = await post<ChatReply>(endpoint + '/chat', { message: q, conversationId })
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
      const outcome = await post<{ message: string }>(endpoint + '/confirm', {
        token: card.token,
        conversationId,
      })
      setActionState((s) => ({ ...s, [card.token]: 'done' }))
      toast(outcome.message)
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
      await api(endpoint + '/conversations/' + deleting.id, { method: 'DELETE' })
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
      await put(endpoint + '/conversations/' + renaming.id, { title })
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
          <HeadingWithHelp
            as="h1"
            label="AI 助手说明"
            help={
              role === 'ADMIN'
                ? '可按教务权限查询经营、班级、讲师、考试和资源信息；业务操作须本人确认。'
                : role === 'TEACHER'
                  ? '仅可查询本人授课班级及授权资料，布置作业、批改和资源操作须本人确认。'
                  : '可咨询课程、报名、教学、课件及知识资料，会话仅本人可访问。'
            }
          >
            {pageTitle}
          </HeadingWithHelp>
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
              <p className="conversation-empty">暂无历史会话</p>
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
                <strong>{pageTitle}</strong>
                <small>
                  <span className="online-dot" /> {model ? 'DeepSeek 已配置' : '本地演示模式'} · RAG
                  知识增强 · {workspace.data?.status.toolCount ?? '—'} 个工具
                </small>
              </div>
            </div>
            <div className="assistant-header-actions">
              <span className="chat-security">
                <CheckCircle2 size={15} /> 操作需本人确认
              </span>
              <button
                type="button"
                className="assistant-tools-trigger"
                title="查看当前角色的可用工具"
                onClick={() => setShowTools(true)}
              >
                <Wrench size={13} /> 工具清单
              </button>
            </div>
            {showTools && (
              <AssistantToolList endpoint={endpoint} onClose={() => setShowTools(false)} />
            )}
          </header>
          <div className="chat-scroll" ref={scroll}>
            {!messages.length ? (
              <div className="chat-welcome">
                <div className="assistant-welcome-art">
                  <ChatIllustration />
                </div>
                <h2>你好，{user?.displayName}！</h2>

                <div className="suggestions">
                  {suggestions.map((s) => (
                    <button key={s.text} onClick={() => send(s.text)}>
                      <span className="suggestion-icon">
                        <s.icon size={20} />
                      </span>
                      <div>
                        <strong>{s.text}</strong>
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
