import { Database, Eye, FileText, Plus, ShieldCheck, Trash2 } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { api, date, message, post } from '../../../shared/api'
import type { KnowledgeDoc, KnowledgeStatus } from '../../../shared/types'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { DocumentImportPanel } from '../../knowledge/components/DocumentImportPanel'
import { KnowledgeChunks } from '../../knowledge/components/KnowledgeChunks'
import { Filter, matches, Table } from '../components/AdminPageShared'

export function AdminKnowledge() {
  const r = useRequest(() =>
      Promise.all([
        api<KnowledgeDoc[]>('/admin/knowledge/documents'),
        api<KnowledgeStatus>('/admin/knowledge/status'),
      ]),
    ),
    toast = useToast(),
    [keyword, setKeyword] = useState(''),
    [form, setForm] = useState<{ title: string; source: string; body: string }>(),
    [preview, setPreview] = useState<KnowledgeDoc>(),
    [del, setDel] = useState<KnowledgeDoc>(),
    [busy, setBusy] = useState(false)
  const [docs, status] = r.data || [[], undefined],
    rows = docs.filter((d) => matches(keyword, d.title, d.source))
  async function add(e: FormEvent) {
    e.preventDefault()
    if (!form) return
    setBusy(true)
    try {
      await post('/admin/knowledge/documents', form)
      setForm(undefined)
      toast('官方知识文档已建立索引')
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function remove() {
    if (!del) return
    setBusy(true)
    try {
      await api('/admin/knowledge/documents/' + del.id, { method: 'DELETE' })
      setDel(undefined)
      toast('文档已删除')
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader
        title="官方知识库管理"
        description="维护向全体学员开放的官方培训指南，并同步维护 Qdrant 向量和 Elasticsearch 关键词索引。"
        action={
          <button
            className="button primary"
            onClick={() => setForm({ title: '', source: '学途无忧 · 教务组', body: '' })}
          >
            <Plus size={17} /> 新增官方资料
          </button>
        }
      />
      <section className="panel knowledge-index">
        <span className="index-logo">
          <Database size={23} />
        </span>
        <div>
          <strong>{status?.embedding || '向量服务'}</strong>
          <p>
            {status?.collection} · {status?.documents || 0} 份文档 / {status?.chunks || 0} 个分块
          </p>
        </div>
        <span className={status?.ready ? 'badge open' : 'badge pending'}>
          <span className="badge-dot" />
          {status?.ready ? '索引可用' : '等待服务'}
        </span>
      </section>
      <DocumentImportPanel admin onImported={r.refresh} />
      <Filter value={keyword} onChange={setKeyword} count={rows.length} />
      <LoadState {...r} retry={r.refresh}>
        <Table headers={['知识标题', '来源', '分块', '创建日期', '操作']} count={rows.length}>
          {rows.map((d) => (
            <tr key={d.id}>
              <td>
                <div className="table-course">
                  <span className="doc-icon official">
                    <FileText size={20} />
                  </span>
                  <strong>{d.title}</strong>
                </div>
              </td>
              <td>{d.source}</td>
              <td>{d.chunks}</td>
              <td>{date(d.createdAt)}</td>
              <td>
                <div className="button-group">
                  <button className="button secondary" onClick={() => setPreview(d)}>
                    <Eye size={14} /> 查看
                  </button>
                  {d.id > 5 && (
                    <button
                      className="icon-button danger"
                      aria-label="删除"
                      onClick={() => setDel(d)}
                    >
                      <Trash2 size={17} />
                    </button>
                  )}
                </div>
              </td>
            </tr>
          ))}
        </Table>
      </LoadState>
      {form && (
        <Modal
          title="新增官方知识文档"
          onClose={() => setForm(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setForm(undefined)}>
                取消
              </button>
              <button
                type="submit"
                form="official-doc-form"
                className="button primary"
                disabled={busy}
              >
                {busy ? '正在索引…' : '导入并索引'}
              </button>
            </>
          }
        >
          <form id="official-doc-form" className="admin-form" onSubmit={add}>
            <label>
              文档名称
              <input
                required
                maxLength={160}
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
              />
            </label>
            <label>
              文档来源
              <input
                maxLength={200}
                value={form.source}
                onChange={(e) => setForm({ ...form, source: e.target.value })}
              />
            </label>
            <label>
              文档正文
              <textarea
                required
                maxLength={20000}
                rows={10}
                value={form.body}
                onChange={(e) => setForm({ ...form, body: e.target.value })}
              />
            </label>
            <div className="notice">
              <ShieldCheck size={18} /> 官方资料将对所有学员可见。
            </div>
          </form>
        </Modal>
      )}
      {preview && (
        <Modal title={preview.title} onClose={() => setPreview(undefined)}>
          <p className="muted">
            {preview.source} · {preview.chunks} 个分块
          </p>
          <div className="doc-body">{preview.body}</div>
          <KnowledgeChunks admin id={preview.id} canReindex />
        </Modal>
      )}
      {del && (
        <Modal
          title="删除官方资料"
          onClose={() => setDel(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setDel(undefined)}>
                取消
              </button>
              <button className="button danger-button" disabled={busy} onClick={remove}>
                确认删除
              </button>
            </>
          }
        >
          <p>删除「{del.title}」及对应检索索引？</p>
        </Modal>
      )}
    </>
  )
}
