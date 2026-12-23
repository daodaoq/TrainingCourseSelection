import { useRequest } from '../../../shared/useRequest'
import { attachmentApi } from '../api'
import { AttachmentList } from './AttachmentList'

export function SubmissionAttachments({ base, id }: { base: string; id: number }) {
  const request = useRequest(() => attachmentApi.submission(base, id), [base, id])
  if (request.loading) return <p className="muted">加载成果附件…</p>
  if (request.error) return <p className="notice">{request.error}</p>
  return request.data?.length ? (
    <div className="attachment-section">
      <strong>学员成果附件</strong>
      <AttachmentList base={base} files={request.data} />
    </div>
  ) : null
}
