import { HeadingWithHelp } from '../../../shared/HelpTip'
import { Database, HardDrive, RefreshCw, Server } from 'lucide-react'
import { useState } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { api, dateTime, message, post, query } from '../../../shared/api'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import { LoadState, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'

type IndexState = { name: string; ready: boolean; documents: number; queries: number }
type SearchState = {
  ready: boolean
  connected: boolean
  course: IndexState
  knowledge: IndexState
  orders: IndexState
  lastSyncAt: string
}
type StorageState = { ready: boolean; bucket: string; files: number; pendingDeletes: number }
type AttachmentState = {
  taskMaterials: number
  submissionFiles: number
  ticketFiles: number
  pendingDeletes: number
}
type MessagingState = {
  ready: boolean
  pending: number
  sending: number
  sent: number
  consumed: number
  dead: number
  queues: { name: string; messages: number; consumers: number }[]
}
type Event = {
  id: number
  route: string
  aggregateId: number
  status: string
  attempts: number
  lastError?: string
  updatedAt: string
}
const routeLabels: Record<string, string> = {
  'knowledge.import': '知识向量索引',
  'knowledge.document.changed': '知识关键词索引',
  'catalog.course.changed': '课程索引',
  'order.activity.created': '订单轨迹索引',
  'notification.delivery': '跨业务通知',
}
const stateLabels: Record<string, string> = {
  PENDING: '待投递',
  SENDING: '发布中',
  SENT: '待消费',
  CONSUMED: '已消费',
  DEAD: '待人工处理',
}

export function MiddlewarePage() {
  const toast = useToast()
  const [busy, setBusy] = useState(false)
  const [status, setStatus] = useState('')
  const [route, setRoute] = useState('')
  const [page, setPage] = useState(1)
  const overview = useRequest(() =>
    Promise.all([
      api<StorageState>('/admin/storage/status'),
      api<SearchState>('/admin/search/status'),
      api<MessagingState>('/admin/messaging/status'),
      api<AttachmentState>('/admin/attachments/statistics'),
    ]),
  )
  const events = useRequest(
    () =>
      api<PageResult<Event>>('/admin/messaging/events' + query({ status, route, page, size: 20 })),
    [status, route, page],
  )
  const [storage, search, mq, attachments] = overview.data || []
  function refresh() {
    overview.refresh()
    events.refresh()
  }
  async function rebuild() {
    setBusy(true)
    try {
      await post('/admin/search/rebuild')
      toast('全文索引重建完成')
      refresh()
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function retry(id: number) {
    try {
      await post('/admin/messaging/events/' + id + '/retry')
      toast('消息已重新进入投递队列')
      refresh()
    } catch (error) {
      toast(message(error), 'error')
    }
  }
  return (
    <>
      <PageHeader title="中间件运行中心" />
      <div className="row-actions">
        <button className="button secondary" onClick={refresh}>
          <RefreshCw size={16} /> 刷新状态
        </button>
        <button className="button primary" onClick={rebuild} disabled={busy}>
          <Database size={16} /> {busy ? '重建中…' : '重建全文索引'}
        </button>
      </div>
      <LoadState {...overview} retry={overview.refresh}>
        <div className="middleware-grid">
          <section className="panel middleware-card">
            <HardDrive size={24} />
            <h2>MinIO 对象存储</h2>
            <span className={'badge ' + (storage?.ready ? 'open' : 'ended')}>
              {storage?.ready ? '可用' : '等待服务'}
            </span>
            <div className="key-values">
              <div>
                <span>私有桶</span>
                <b>{storage?.bucket}</b>
              </div>
              <div>
                <span>已归档文件</span>
                <b>{storage?.files}</b>
              </div>
              <div>
                <span>任务附件 / 成果附件</span>
                <b>
                  {attachments?.taskMaterials ?? 0} / {attachments?.submissionFiles ?? 0}
                </b>
              </div>
              <div>
                <span>工单附件</span>
                <b>{attachments?.ticketFiles ?? 0}</b>
              </div>
              <div>
                <span>待清理对象</span>
                <b>{(storage?.pendingDeletes ?? 0) + (attachments?.pendingDeletes ?? 0)}</b>
              </div>
            </div>
          </section>
          <section className="panel middleware-card">
            <Database size={24} />
            <h2>Elasticsearch</h2>
            <span className={'badge ' + (search?.ready ? 'open' : 'pending')}>
              {search?.ready ? '索引可用' : '正在恢复'}
            </span>
            <div className="key-values">
              {search &&
                (
                  [
                    ['课程索引', search.course],
                    ['知识片段', search.knowledge],
                    ['订单事件', search.orders],
                  ] as const
                ).map(([label, index]) => (
                  <div key={index.name}>
                    <span>{label}</span>
                    <b>
                      {index.documents} 条 · {index.queries} 次查询
                    </b>
                  </div>
                ))}
            </div>
          </section>
          <section className="panel middleware-card">
            <Server size={24} />
            <h2>RabbitMQ 事件总线</h2>
            <span className={'badge ' + (mq?.ready ? 'open' : 'ended')}>
              {mq?.ready ? '可用' : '等待连接'}
            </span>
            <div className="key-values">
              <div>
                <span>待发布 / 发布中</span>
                <b>
                  {mq?.pending || 0} / {mq?.sending || 0}
                </b>
              </div>
              <div>
                <span>待消费 / 已消费</span>
                <b>
                  {mq?.sent || 0} / {mq?.consumed || 0}
                </b>
              </div>
              <div>
                <span>人工处理</span>
                <b>{mq?.dead || 0}</b>
              </div>
              <div>
                <span>队列 / 在线消费者</span>
                <b>
                  {mq?.queues.length || 0} /{' '}
                  {mq?.queues.reduce((sum, item) => sum + item.consumers, 0) || 0}
                </b>
              </div>
            </div>
          </section>
        </div>
      </LoadState>
      <div className="section-heading">
        <HeadingWithHelp
          label="消息投递流程"
          help="业务事务写入 Outbox，由 RabbitMQ 发布确认；消费者完成业务操作后标记已消费。失败消息支持重投。"
        >
          事务消息运行轨迹
        </HeadingWithHelp>
      </div>
      <div className="filter-panel inline-filter">
        <select
          value={route}
          onChange={(e) => {
            setRoute(e.target.value)
            setPage(1)
          }}
        >
          <option value="">全部业务事件</option>
          {Object.entries(routeLabels).map(([key, label]) => (
            <option key={key} value={key}>
              {label}
            </option>
          ))}
        </select>
        <select
          value={status}
          onChange={(e) => {
            setStatus(e.target.value)
            setPage(1)
          }}
        >
          <option value="">全部投递状态</option>
          {Object.entries(stateLabels).map(([key, label]) => (
            <option key={key} value={key}>
              {label}
            </option>
          ))}
        </select>
        <span className="muted">共 {events.data?.total || 0} 条</span>
      </div>
      <LoadState {...events} retry={events.refresh}>
        <AdminTable
          headers={[
            '事件编号',
            '业务通道',
            '业务编号',
            '投递状态',
            '尝试次数',
            '最近更新时间',
            '操作',
          ]}
          count={events.data?.items.length || 0}
        >
          {(events.data?.items || []).map((event) => (
            <tr key={event.id}>
              <td>#{event.id}</td>
              <td>
                <strong>{routeLabels[event.route] || event.route}</strong>
                <small>{event.route}</small>
              </td>
              <td>#{event.aggregateId}</td>
              <td>
                <span
                  className={
                    'badge ' +
                    (event.status === 'CONSUMED'
                      ? 'completed'
                      : event.status === 'DEAD'
                        ? 'ended'
                        : 'pending')
                  }
                >
                  {stateLabels[event.status]}
                </span>
                {event.lastError && <small>{event.lastError}</small>}
              </td>
              <td>{event.attempts}</td>
              <td>{dateTime(event.updatedAt)}</td>
              <td>
                {event.status === 'DEAD' ? (
                  <button className="button secondary" onClick={() => retry(event.id)}>
                    重试
                  </button>
                ) : (
                  '—'
                )}
              </td>
            </tr>
          ))}
        </AdminTable>
        {events.data && (
          <Pagination
            page={events.data.page}
            totalPages={events.data.totalPages}
            total={events.data.total}
            onChange={setPage}
          />
        )}
      </LoadState>
    </>
  )
}
