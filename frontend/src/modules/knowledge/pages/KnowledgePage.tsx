import {
  ArrowRight,
  BookOpen,
  Database,
  FileText,
  Layers,
  Plus,
  Search,
  ShieldCheck,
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
          <span className="workspace-kicker">KNOWLEDGE LIBRARY</span>
          <h1>RAG 知识库</h1>
          <p>收集课程规则与自己的学习资料，使用语义检索快速找到有用内容。</p>
          <div className="knowledge-inline-metrics">
            <span>
              <FileText size={17} />
              <b>{status?.documents || 0}</b> 份文档
            </span>
            <span>
              <Layers size={17} />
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
            <strong>{status?.embedding}</strong>
            <p>集合：{status?.collection}</p>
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
                  <h2>知识文档</h2>
                  <p>官方资料与个人导入资料</p>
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
              <div className="knowledge-note">
                <ShieldCheck size={17} /> 官方文档只读，个人文档仅对当前账号可见。
              </div>
            </section>
            <DocumentImportPanel onImported={r.refresh} />
          </div>
          <section className="panel knowledge-query-panel">
            <div className="panel-heading">
              <div>
                <h2>混合检索测试</h2>
                <p>输入问题，查看 Qdrant 实际召回片段</p>
              </div>
              <Search size={21} className="accent" />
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
                <p>尝试搜索报名、转班、退款或学习规则。</p>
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
          <div className="notice">
            在此直接粘贴文本（最大 20,000 字符）；需要保留原始文件时请使用文件导入面板。
          </div>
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
            文档正文{' '}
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
            <FileText size={17} />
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
