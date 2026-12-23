import { useState } from 'react'
import { message } from '../../../shared/api'
import { FilePicker } from '../../../shared/FilePicker'
import { Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { attachmentApi, uploadAttachments } from '../api'
import { AttachmentList } from './AttachmentList'

export function MaterialEditor({
  base,
  id,
  title,
  onClose,
}: {
  base: string
  id: number
  title: string
  onClose: () => void
}) {
  const request = useRequest(() => attachmentApi.assignment(base, id), [base, id])
  const [files, setFiles] = useState<File[]>([])
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  const existing = request.data?.materials || []
  async function save() {
    setBusy(true)
    try {
      await uploadAttachments(base + '/assignments/' + id + '/materials', {}, files)
      setFiles([])
      request.refresh()
      toast('任务附件已添加')
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function remove(fileId: number) {
    setBusy(true)
    try {
      await attachmentApi.removeMaterial(base, id, fileId)
      request.refresh()
      toast('任务附件已删除')
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <Modal
      title={'任务附件 · ' + title}
      onClose={() => {
        if (!busy) onClose()
      }}
      footer={
        <>
          <button className="button secondary" disabled={busy} onClick={onClose}>
            关闭
          </button>
          <button
            className="button primary"
            disabled={busy || request.loading || !!request.error || !files.length}
            onClick={save}
          >
            上传附件
          </button>
        </>
      }
    >
      {request.loading ? (
        <p className="muted">加载附件…</p>
      ) : request.error ? (
        <p className="notice">{request.error}</p>
      ) : (
        <>
          <AttachmentList files={existing} base={base} onRemove={remove} disabled={busy} />
          {existing.length < 3 && (
            <FilePicker
              files={files}
              onChange={setFiles}
              maxFiles={3 - existing.length}
              disabled={busy}
            />
          )}
          {existing.length === 3 && <p className="muted">已添加 3 个任务附件</p>}
        </>
      )}
    </Modal>
  )
}
