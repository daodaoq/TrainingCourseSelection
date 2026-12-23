import { HeadingWithHelp } from '../../../shared/HelpTip'
import {
  AlertCircle,
  CheckCircle2,
  Download,
  FileText,
  FileUp,
  LoaderCircle,
  RotateCcw,
} from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { api, dateTime, message, post } from '../../../shared/api'
import { LoadState, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
interface ImportJob {
  id: number
  title: string
  source: string
  fileName: string
  fileType: string
  textLength: number
  pageCount: number
  status: 'PENDING' | 'RUNNING' | 'SUCCEEDED' | 'FAILED'
  attempts: number
  documentId?: number
  fileId?: number
  errorMessage?: string
  createdAt: string
  updatedAt: string
}
const labels = {
  PENDING: '等待索引',
  RUNNING: '正在向量化',
  SUCCEEDED: '索引完成',
  FAILED: '索引失败',
}
export function DocumentImportPanel({
  admin = false,
  onImported,
}: {
  admin?: boolean
  onImported: () => void
}) {
  const endpoint = admin ? '/admin/knowledge/imports' : '/knowledge/imports',
    r = useRequest(() => api<ImportJob[]>(endpoint), [endpoint]),
    toast = useToast()
  const input = useRef<HTMLInputElement>(null),
    previousSuccess = useRef<number | undefined>(undefined),
    [busy, setBusy] = useState(false)
  const jobs = r.data || [],
    running = jobs.some((j) => j.status === 'PENDING' || j.status === 'RUNNING')
  useEffect(() => {
    if (!running) return
    const refreshVisible = () => {
      if (!document.hidden) r.refresh()
    }
    const timer = setInterval(refreshVisible, 3000)
    document.addEventListener('visibilitychange', refreshVisible)
    return () => {
      clearInterval(timer)
      document.removeEventListener('visibilitychange', refreshVisible)
    }
  }, [running, r.refresh])
  useEffect(() => {
    if (!r.data) return
    const count = r.data.filter((j) => j.status === 'SUCCEEDED').length
    if (previousSuccess.current !== undefined && count > previousSuccess.current) onImported()
    previousSuccess.current = count
  }, [r.data, onImported])
  async function upload(file: File | undefined) {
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
        const result = await response.json().catch(() => null)
        const fallback =
          response.status === 413 ? '文件超过上传大小限制' : '文档上传失败，请稍后重试'
        throw new Error(result?.message || fallback)
      }
      toast('文档已解析，已进入异步索引队列')
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
      if (input.current) input.current.value = ''
    }
  }
  async function retry(id: number) {
    try {
      await post(endpoint + '/' + id + '/retry')
      toast('已重新加入索引队列')
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    }
  }
  return (
    <section className="panel knowledge-import-panel">
      <div className="panel-heading">
        <div>
          <HeadingWithHelp
            label="文件导入说明"
            help="支持 PDF、DOCX、TXT、Markdown，最大 8 MB / 60,000 字符。PDF 需含可提取文本。原件保存在 MinIO，索引任务后台执行。"
          >
            文件导入
          </HeadingWithHelp>
        </div>
        <label className={'button primary upload-button ' + (busy ? 'disabled' : '')}>
          <FileUp size={17} />
          {busy ? '解析中…' : '上传文件'}
          <input
            ref={input}
            type="file"
            accept=".pdf,.docx,.txt,.md,.markdown"
            disabled={busy}
            onChange={(e) => upload(e.target.files?.[0])}
          />
        </label>
      </div>
      <LoadState {...r} retry={r.refresh}>
        {jobs.length ? (
          <div className="import-job-list">
            {jobs.map((j) => (
              <article className="import-job" key={j.id}>
                <span className="doc-icon">
                  <FileText size={21} />
                </span>
                <div className="grow">
                  <strong>{j.title}</strong>
                  <small>
                    {j.fileType} · {j.textLength.toLocaleString()} 字符
                    {j.pageCount > 0 ? ' · ' + j.pageCount + ' 页' : ''} · {dateTime(j.createdAt)}
                  </small>
                  {j.status === 'FAILED' && <p className="form-error">{j.errorMessage}</p>}
                </div>
                <span
                  className={
                    'badge ' +
                    (j.status === 'SUCCEEDED'
                      ? 'completed'
                      : j.status === 'FAILED'
                        ? 'ended'
                        : 'pending')
                  }
                >
                  {j.status === 'RUNNING' ? (
                    <LoaderCircle size={13} className="spin" />
                  ) : j.status === 'SUCCEEDED' ? (
                    <CheckCircle2 size={13} />
                  ) : j.status === 'FAILED' ? (
                    <AlertCircle size={13} />
                  ) : (
                    <span className="badge-dot" />
                  )}
                  {labels[j.status]}
                </span>
                {j.fileId && (
                  <a
                    className="button secondary"
                    href={'/api' + (admin ? '/admin/files/' : '/files/') + j.fileId + '/download'}
                  >
                    <Download size={14} /> 原件
                  </a>
                )}
                {j.status === 'FAILED' && j.attempts < 3 && (
                  <button className="button secondary" onClick={() => retry(j.id)}>
                    <RotateCcw size={14} /> 重试
                  </button>
                )}
              </article>
            ))}
          </div>
        ) : (
          <div className="import-empty">
            <FileUp size={24} />
            <span>暂无导入记录</span>
          </div>
        )}
      </LoadState>
    </section>
  )
}
