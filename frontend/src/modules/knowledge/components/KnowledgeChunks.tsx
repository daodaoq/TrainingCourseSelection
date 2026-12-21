import { Layers, RotateCcw } from 'lucide-react'
import { useState } from 'react'
import { api, message, post } from '../../../shared/api'
import { LoadState, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
interface Chunk {
  number: number
  characters: number
  text: string
}
export function KnowledgeChunks({
  id,
  admin = false,
  canReindex = false,
}: {
  id: number
  admin?: boolean
  canReindex?: boolean
}) {
  const endpoint = (admin ? '/admin' : '') + '/knowledge/documents/' + id,
    r = useRequest(() => api<Chunk[]>(endpoint + '/chunks'), [id]),
    toast = useToast()
  const [busy, setBusy] = useState(false),
    [open, setOpen] = useState(false)
  async function reindex() {
    setBusy(true)
    try {
      await post(endpoint + '/reindex')
      toast('向量索引已重建')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <div className="chunks-view">
      <div className="chunks-heading">
        <button className="button secondary" onClick={() => setOpen(!open)}>
          <Layers size={17} />
          {open ? '隐藏文档分块' : '查看文档分块'}
        </button>
        {canReindex && (
          <button className="button secondary" disabled={busy} onClick={reindex}>
            <RotateCcw size={15} />
            {busy ? '正在重建…' : '重建索引'}
          </button>
        )}
      </div>
      {open && (
        <LoadState {...r} retry={r.refresh}>
          <div className="chunk-preview-list">
            {r.data?.map((c) => (
              <article key={c.number}>
                <div>
                  <strong>分块 {c.number}</strong>
                  <small>{c.characters} 字符</small>
                </div>
                <p>{c.text}</p>
              </article>
            ))}
          </div>
        </LoadState>
      )}
    </div>
  )
}
