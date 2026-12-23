import { Download, FileText, Trash2 } from 'lucide-react'
import { formatFileSize } from '../../../shared/FilePicker'
import type { Attachment } from '../api'

export function AttachmentList({
  files,
  base,
  onRemove,
  disabled,
}: {
  files: Attachment[]
  base: string
  onRemove?: (id: number) => void
  disabled?: boolean
}) {
  if (!files.length) return null
  return (
    <div className="attachment-list">
      {files.map((file) => (
        <div className="picked-file" key={file.id}>
          <span className="file-picker-icon">
            <FileText size={17} />
          </span>
          <div className="file-picker-name">
            <strong title={file.name}>{file.name}</strong>
            <small>{formatFileSize(file.sizeBytes)}</small>
          </div>
          <a
            className="icon-button"
            href={'/api' + base + '/' + file.id + '/download'}
            title={'下载 ' + file.name}
            aria-label={'下载 ' + file.name}
          >
            <Download size={16} />
          </a>
          {onRemove && (
            <button
              className="icon-button danger"
              type="button"
              title={'删除 ' + file.name}
              aria-label={'删除 ' + file.name}
              disabled={disabled}
              onClick={() => onRemove(file.id)}
            >
              <Trash2 size={16} />
            </button>
          )}
        </div>
      ))}
    </div>
  )
}
