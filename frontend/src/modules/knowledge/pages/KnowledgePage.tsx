import { HelpTip, HeadingWithHelp } from '../../../shared/HelpTip'
import { IconTile } from '../../../shared/IconTile'
import {
  ArrowRight,
  BookOpen,
  Database,
  FileText,
  Layers,
  Plus,
  Search,
  Trash2,
} from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { api, date, message, post } from '../../../shared/api'
import type { KnowledgeDoc, KnowledgeStatus, SearchResult } from '../../../shared/types'
import { Empty, LoadState, Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { DocumentImportPanel } from '../components/DocumentImportPanel'
import { KnowledgeChunks } from '../components/KnowledgeChunks'
import { KnowledgeIllustration } from '../../../shared/illustrations/KnowledgeIllustration'
export function KnowledgePage() {
  const toast = useToast(),
    r = useRequest(() =>
      Promise.all([
        api<KnowledgeDoc[]>('/knowledge/documents'),
        api<KnowledgeStatus>('/knowledge/status'),
      ]),
    )
  const [importing, setImporting] = useState(false),
    [title, setTitle] = useState(''),
    [body, setBody] = useState(''),
    [source, setSource] = useState(''),
    [busy, setBusy] = useState(false),
    [preview, setPreview] = useState<KnowledgeDoc>(),
    [deleting, setDeleting] = useState<KnowledgeDoc>(),
    [query, setQuery] = useState(''),
    [result, setResult] = useState<SearchResult>(),
    [searching, setSearching] = useState(false)
  const [docs, status] = r.data || [[], undefined]
  async function add() {
    setBusy(true)
    try {
      await post('/knowledge/documents', { title, source, body })
      toast('文档已导入，关键词索引异步同步')
      setImporting(false)
      setTitle('')
      setBody('')
      setSource('')
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function remove() {
    if (!deleting) return
    setBusy(true)
    try {
      await api('/knowledge/documents/' + deleting.id, { method: 'DELETE' })
      setDeleting(undefined)
      r.refresh()
      toast('个人文档已删除，向量与关键词索引将同步清理')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function search(e: FormEvent) {
    e.preventDefault()
    setSearching(true)
    try {
      setResult(await post<SearchResult>('/knowledge/search', { query, limit: 5 }))
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setSearching(false)
    }
  }
  return (
    <div className="knowledge-space">
      <header className="knowledge-intro">
        <div>
          <h1>RAG 知识库</h1>

          <div className="knowledge-inline-metrics">
            <span>
              <IconTile size="medium">
                <FileText size={17} />
              </IconTile>
              <b>{status?.documents || 0}</b> 份文档
            </span>
            <span>
              <IconTile size="medium" tone="green">
                <Layers size={17} />
              </IconTile>
              <b>{status?.chunks || 0}</b> 个分块
            </span>
          </div>
          <button className="button primary" onClick={() => setImporting(true)}>
            <Plus size={17} /> 导入文本资料
          </button>
        </div>
        <KnowledgeIllustration className="knowledge-intro-art" />
      </header>
      <LoadState {...r} retry={r.refresh}>
        <section className="panel knowledge-index">
          <div className="index-logo">
            <Database size={24} />
          </div>
          <div>
            <div className="inline-help">
              <strong>{status?.embedding}</strong>
              <HelpTip label="向量索引集合">集合：{status?.collection}</HelpTip>
            </div>
          </div>
          <span className={'badge ' + (status?.ready ? 'open' : 'pending')}>
            <span className="badge-dot" />
            {status?.ready ? '索引可用' : '等待服务'}
          </span>
        </section>
        <div className="knowledge-grid library-workbench">
          <div className="library-column">
            <section className="panel">
              <div className="panel-heading">
                <div>
                  <HeadingWithHelp help="官方文档只读，个人文档仅本人可见。" label="文档权限说明">
                    知识文档
                  </HeadingWithHelp>
                </div>
                <span className="tag">{docs.length} 份</span>
              </div>
              <div className="doc-list">
                {docs.length ? (
                  docs.map((d) => (
                    <div className="doc-row" key={d.id}>
                      <span className={'doc-icon ' + (d.official ? 'official' : 'personal')}>
                        <FileText size={22} />
                      </span>
                      <button className="doc-summary" onClick={() => setPreview(d)}>
                        <strong>{d.title}</strong>
                        <small>
                          {d.source} · {d.chunks} 个分块
                        </small>
                      </button>
                      <span className="tag">{d.official ? '官方' : '个人'}</span>
                      {!d.official && (
                        <button
                          className="icon-button danger"
                          aria-label="删除文档"
                          onClick={() => setDeleting(d)}
                        >
                          <Trash2 size={17} />
                        </button>
                      )}
                    </div>
                  ))
                ) : (
                  <Empty title="还没有知识文档" />
                )}
              </div>
            </section>
            <DocumentImportPanel onImported={r.refresh} />
          </div>
          <section className="panel knowledge-query-panel">
            <div className="panel-heading">
              <div>
                <HeadingWithHelp
                  label="混合检索说明"
                  help="同时使用关键词和向量召回，去重后按 RRF 排名融合。某一路服务暂不可用时，使用其余可用通道。"
                >
                  混合检索测试
                </HeadingWithHelp>
              </div>
              <IconTile size="medium">
                <Search size={19} />
              </IconTile>
            </div>
            <form className="knowledge-search" onSubmit={search}>
              <div className="search-input">
                <Search size={18} />
                <input
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="例如：什么情况可以退费？"
                  required
                  maxLength={1000}
                />
              </div>
              <button className="button primary" disabled={searching}>
                {searching ? '检索中…' : '搜索'}
                <ArrowRight size={16} />
              </button>
            </form>
            {result ? (
              <div className="search-results">
                <div className="results-line">
                  <strong>召回 {result.hits.length} 条</strong>
                  <span>{result.retrieval.rerankMethod} 相关度</span>
                </div>
                <div className="retrieval-trace">
                  <span className="tag">
                    向量：
                    {result.retrieval.vectorAvailable
                      ? result.retrieval.vectorCandidates + ' 条'
                      : '暂不可用'}
                  </span>
                  <span className="tag">
                    关键词：
                    {result.retrieval.keywordAvailable
                      ? result.retrieval.keywordCandidates + ' 条'
                      : '暂不可用'}
                  </span>
                  <span>
                    去重后 {result.retrieval.uniqueCandidates} 条 · {result.retrieval.rerankMethod}
                  </span>
                </div>
                {result.hits.length ? (
                  result.hits.map((h, i) => (
                    <article className="hit-card" key={i}>
                      <div>
                        <span className="hit-index">{i + 1}</span>
                        <strong>{h.title}</strong>
                        <span className="score">{h.score.toFixed(4)}</span>
                      </div>
                      <small>
                        来源：{h.source} · 分块 {h.chunk}
                      </small>
                      <p>{h.text}</p>
                    </article>
                  ))
                ) : (
                  <Empty title="未检索到相关资料" />
                )}
              </div>
            ) : (
              <div className="search-placeholder">
                <BookOpen size={36} strokeWidth={1.3} />
                <p>请输入检索关键词</p>
              </div>
            )}
          </section>
        </div>
      </LoadState>
      {importing && (
        <Modal
          title="导入知识文档"
          onClose={() => {
            if (!busy) setImporting(false)
          }}
          footer={
            <>
              <button
                className="button secondary"
                onClick={() => setImporting(false)}
                disabled={busy}
              >
                取消
              </button>
              <button
                className="button primary"
                disabled={busy || !title.trim() || !body.trim()}
                onClick={add}
              >
                {busy ? '正在分块与向量化…' : '导入并建立索引'}
              </button>
            </>
          }
        >
          <label className="field-label">
            文档标题{' '}
            <input
              value={title}
              maxLength={160}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="输入文档标题"
            />
          </label>
          <label className="field-label">
            来源{' '}
            <input
              value={source}
              maxLength={200}
              onChange={(e) => setSource(e.target.value)}
              placeholder="个人导入"
            />
          </label>
          <label className="field-label">
            <span className="inline-help">
              文档正文{' '}
              <HelpTip label="文本导入限制">文本最大 20,000 字符。保留原件请使用文件导入。</HelpTip>
            </span>
            <textarea
              rows={7}
              value={body}
              maxLength={20000}
              onChange={(e) => setBody(e.target.value)}
              placeholder="粘贴培训知识内容…"
            />
          </label>
        </Modal>
      )}
      {preview && (
        <Modal
          title={preview.title}
          onClose={() => setPreview(undefined)}
          footer={
            <button className="button primary" onClick={() => setPreview(undefined)}>
              关闭
            </button>
          }
        >
          <div className="notice">
            <IconTile size="medium">
              <FileText size={17} />
            </IconTile>
            {preview.source} · {preview.chunks} 个分块 · {date(preview.createdAt)}
          </div>
          <div className="doc-body">{preview.body}</div>
          <KnowledgeChunks id={preview.id} canReindex={!preview.official} />
        </Modal>
      )}
      {deleting && (
        <Modal
          title="删除个人文档"
          onClose={() => setDeleting(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setDeleting(undefined)}>
                取消
              </button>
              <button className="button danger-button" disabled={busy} onClick={remove}>
                确认删除
              </button>
            </>
          }
        >
          <p>删除「{deleting.title}」及对应检索索引？</p>
        </Modal>
      )}
    </div>
  )
}
