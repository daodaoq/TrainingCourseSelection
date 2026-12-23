import { HeadingWithHelp } from '../../../shared/HelpTip'
import { Download, FileText, HardDrive, Search, Trash2, Upload } from 'lucide-react'
import { useRef, useState } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { api, dateTime, message, query } from '../../../shared/api'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'

type StoredFile = {
  id: number
  name: string
  contentType: string
  sizeBytes: number
  sha256: string
  purpose: 'RESOURCE' | 'KNOWLEDGE_IMPORT'
  official: boolean
  deletable: boolean
  createdAt: string
}

export function FileLibraryPage({ admin = false }: { admin?: boolean }) {
  const endpoint = admin ? '/admin/files' : '/files'
  const [keyword, setKeyword] = useState('')
  const [purpose, setPurpose] = useState('')
  const [page, setPage] = useState(1)
  const [busy, setBusy] = useState(false)
  const [deleting, setDeleting] = useState<StoredFile>()
  const input = useRef<HTMLInputElement>(null)
  const toast = useToast()
  const request = useRequest(
    () =>
      api<PageResult<StoredFile>>(endpoint + '/page' + query({ keyword, purpose, page, size: 20 })),
    [endpoint, keyword, purpose, page],
  )
  async function upload(file?: File) {
    if (!file) return
    if (file.size > 8 * 1024 * 1024) {
      toast('文件最大 8 MB', 'error')
      return
    }
    setBusy(true)
    try {
      const body = new FormData()
      body.append('file', file)
      const response = await fetch('/api' + endpoint, {
        method: 'POST',
        credentials: 'same-origin',
        body,
      })
      if (!response.ok) {
        const data = await response.json().catch(() => null)
        throw new Error(data?.message || '文件上传失败')
      }
      toast('文件上传成功')
      setPage(1)
      request.refresh()
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
      if (input.current) input.current.value = ''
    }
  }
  async function remove() {
    if (!deleting) return
    setBusy(true)
    try {
      await api(endpoint + '/' + deleting.id, { method: 'DELETE' })
      toast('资料已删除')
      setDeleting(undefined)
      setPage(1)
      request.refresh()
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }
  const rows = request.data?.items || []
  return (
    <div>
      <PageHeader title={admin ? '官方文件管理' : '学习资料库'} />
      <section className="panel storage-intro">
        <div className="storage-intro-icon">
          <HardDrive size={34} strokeWidth={1.3} />
        </div>
        <div className="grow">
          <HeadingWithHelp
            label="资料上传说明"
            help="单文件最大 8 MB。文件存入 MinIO 私有桶，下载时校验权限、大小及 SHA-256。知识导入原件不可直接删除。"
          >
            {admin ? '官方资料空间' : '我的资料空间'}
          </HeadingWithHelp>
        </div>
        <label className={'button primary' + (busy ? ' disabled' : '')}>
          <Upload size={17} />
          {busy ? '上传中…' : '上传资料'}
          <input
            ref={input}
            type="file"
            hidden
            disabled={busy}
            onChange={(e) => upload(e.target.files?.[0])}
          />
        </label>
      </section>
      <div className="filter-panel inline-filter">
        <div className="search-input">
          <Search size={18} />
          <input
            value={keyword}
            placeholder="搜索文件名…"
            onChange={(e) => {
              setKeyword(e.target.value)
              setPage(1)
            }}
          />
        </div>
        <select
          value={purpose}
          onChange={(e) => {
            setPurpose(e.target.value)
            setPage(1)
          }}
        >
          <option value="">全部文件</option>
          <option value="RESOURCE">学习资料</option>
          <option value="KNOWLEDGE_IMPORT">知识导入原件</option>
        </select>
        <span className="muted">共 {request.data?.total || 0} 个文件</span>
      </div>
      <LoadState {...request} retry={request.refresh}>
        <AdminTable headers={['文件', '用途', '大小', '上传时间', '操作']} count={rows.length}>
          {rows.map((file) => (
            <tr key={file.id}>
              <td>
                <div className="table-course">
                  <FileText size={20} />
                  <div>
                    <strong>{file.name}</strong>
                    <small title={file.sha256}>SHA-256: {file.sha256.slice(0, 12)}…</small>
                  </div>
                </div>
              </td>
              <td>
                <span className="tag">{file.official ? '官方' : '个人'}</span>
                <small>{file.purpose === 'RESOURCE' ? '学习资料' : 'RAG 原件'}</small>
              </td>
              <td>{(file.sizeBytes / 1024).toFixed(1)} KB</td>
              <td>{dateTime(file.createdAt)}</td>
              <td>
                <div className="storage-actions">
                  <a
                    className="button secondary"
                    href={'/api' + endpoint + '/' + file.id + '/download'}
                  >
                    <Download size={15} /> 下载
                  </a>
                  {file.deletable && (
                    <button className="button secondary" onClick={() => setDeleting(file)}>
                      <Trash2 size={15} /> 删除
                    </button>
                  )}
                </div>
              </td>
            </tr>
          ))}
        </AdminTable>
        {request.data && (
          <Pagination
            page={request.data.page}
            totalPages={request.data.totalPages}
            total={request.data.total}
            onChange={setPage}
          />
        )}
      </LoadState>
      {deleting && (
        <Modal
          title="删除资料"
          onClose={() => !busy && setDeleting(undefined)}
          footer={
            <>
              <button
                className="button secondary"
                disabled={busy}
                onClick={() => setDeleting(undefined)}
              >
                取消
              </button>
              <button className="button primary" disabled={busy} onClick={remove}>
                确认删除
              </button>
            </>
          }
        >
          <p>删除「{deleting.name}」后将无法再下载该文件。</p>
        </Modal>
      )}
    </div>
  )
}
