import { ClipboardCheck, Database, Sparkles, Timer } from 'lucide-react'
import { api } from '../../../shared/api'
import type { AiMetrics } from '../../../shared/extendedTypes'
import { LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { Table } from '../components/AdminExtendedShared'

export function AdminAI() {
  const r = useRequest(() => api<AiMetrics>('/admin/ai/metrics')),
    data = r.data
  const stats = [
    { label: '对话请求（7天）', value: data?.requests ?? 0, icon: Sparkles, color: 'purple' },
    { label: '工具调用次数', value: data?.toolCalls ?? 0, icon: ClipboardCheck, color: 'blue' },
    { label: '检索请求次数', value: data?.retrieval.requests ?? 0, icon: Database, color: 'green' },
    { label: '平均响应（ms）', value: data?.averageMs ?? 0, icon: Timer, color: 'orange' },
  ]
  return (
    <>
      <PageHeader
        title="AI 与 RAG 运行分析"
        description="统计最近 7 天的聚合指标；不展示学员聊天正文或私有知识文档。"
      />
      <LoadState {...r} retry={r.refresh}>
        <div className="stats-grid">
          {stats.map((s) => (
            <div className="stat-card" key={s.label}>
              <span className={'stat-icon ' + s.color}>
                <s.icon size={21} />
              </span>
              <div>
                <span>{s.label}</span>
                <strong>{s.value}</strong>
              </div>
            </div>
          ))}
        </div>
        <div className="dashboard-lower">
          <section className="panel metric-panel">
            <div className="panel-heading">
              <div>
                <h2>智能对话模式</h2>
              </div>
            </div>
            <div className="metric-block">
              <div className="metric-caption">
                <span>DeepSeek 模型</span>
                <strong>{data?.deepseek || 0} 次</strong>
              </div>
              <div className="progress-track">
                <div
                  style={{
                    width: (data?.requests ? (data.deepseek / data.requests) * 100 : 0) + '%',
                  }}
                />
              </div>
              <div className="metric-caption">
                <span>本地模式</span>
                <strong>{data?.local || 0} 次</strong>
              </div>
              <div className="progress-track">
                <div
                  style={{
                    width: (data?.requests ? (data.local / data.requests) * 100 : 0) + '%',
                    background: '#a2a2a2',
                  }}
                />
              </div>
              <div className="metric-caption">
                <span>工具调用成功率</span>
                <strong>
                  {data?.toolCalls ? Math.round((data.successfulTools / data.toolCalls) * 100) : 0}%
                </strong>
              </div>
              <div className="progress-track">
                <div
                  style={{
                    width:
                      (data?.toolCalls ? (data.successfulTools / data.toolCalls) * 100 : 0) + '%',
                  }}
                />
              </div>
            </div>
          </section>
          <section className="panel metric-panel">
            <div className="panel-heading">
              <div>
                <h2>RAG 检索运行情况</h2>
                <p>{data?.retrieval.embeddingMode}</p>
              </div>
              <Database size={20} />
            </div>
            <div className="key-values metric-block">
              <div>
                <span>成功检索</span>
                <b>
                  {data?.retrieval.success || 0} / {data?.retrieval.requests || 0}
                </b>
              </div>
              <div>
                <span>累计命中片段</span>
                <b>{data?.retrieval.totalHits || 0}</b>
              </div>
              <div>
                <span>平均检索耗时</span>
                <b>{data?.retrieval.averageMs || 0} ms</b>
              </div>
              <div>
                <span>对话引用来源</span>
                <b>{data?.sources || 0} 条</b>
              </div>
            </div>
          </section>
        </div>
        <div className="section-heading">
          <div>
            <h2>工具调用排行榜</h2>
          </div>
        </div>
        <Table
          headers={['工具名称', '调用次数', '使用分布', '成功次数', '平均耗时(ms)']}
          count={data?.tools.length || 0}
        >
          {data?.tools.map((t) => (
            <tr key={t.name}>
              <td>
                <strong>{t.name}</strong>
              </td>
              <td>{t.calls}</td>
              <td>
                <div className="metric-bar">
                  <span style={{ width: (t.calls / (data.toolCalls || 1)) * 100 + '%' }} />
                </div>
              </td>
              <td>{t.success}</td>
              <td>{t.averageMs}</td>
            </tr>
          ))}
        </Table>
      </LoadState>
    </>
  )
}
