import { useRef, useState } from 'react'
import { FileText, Paperclip, Upload, X } from 'lucide-react'

export function formatFileSize(bytes: number) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

export function FilePicker({
  files,
  onChange,
  maxFiles = 3,
  maxBytes = 8 * 1024 * 1024,
  disabled = false,
  label = '添加附件',
}: {
  files: File[]
  onChange: (files: File[]) => void
  maxFiles?: number
  maxBytes?: number
  disabled?: boolean
  label?: string
}) {
  const input = useRef<HTMLInputElement>(null)
  const [error, setError] = useState('')
  const [dragging, setDragging] = useState(false)

  function choose(incoming: File[]) {
    if (disabled || !incoming.length) return
    const next = maxFiles === 1 ? incoming : [...files, ...incoming]
    if (next.length > maxFiles) {
      setError('最多选择 ' + maxFiles + ' 个文件')
      return
    }
    if (next.some((f) => !f.size || f.size > maxBytes)) {
      setError('请选择非空且不超过 ' + formatFileSize(maxBytes) + ' 的文件')
      return
    }
    setError('')
    onChange(next)
  }

  return (
    <div
      className={'file-picker' + (dragging ? ' dragging' : '')}
      onDragOver={(event) => {
        event.preventDefault()
        if (!disabled) setDragging(true)
      }}
      onDragLeave={() => setDragging(false)}
      onDrop={(event) => {
        event.preventDefault()
        setDragging(false)
        choose(Array.from(event.dataTransfer.files))
      }}
    >
      <input
        ref={input}
        type="file"
        hidden
        multiple={maxFiles > 1}
        disabled={disabled}
        onChange={(event) => {
          choose(Array.from(event.target.files || []))
          event.target.value = ''
        }}
      />
      <div className="file-picker-toolbar">
        <button
          type="button"
          className="button secondary file-picker-button"
          disabled={disabled || (maxFiles > 1 && files.length >= maxFiles)}
          onClick={() => input.current?.click()}
        >
          {maxFiles === 1 ? <Upload size={16} /> : <Paperclip size={16} />}
          {maxFiles === 1 && files.length ? '更换文件' : label}
        </button>
        <small>
          {maxFiles > 1 ? '最多 ' + maxFiles + ' 个 · ' : ''}单个 ≤ {formatFileSize(maxBytes)}
        </small>
      </div>
      {files.map((file, index) => (
        <div className="picked-file" key={file.name + index}>
          <span className="file-picker-icon">
            <FileText size={17} />
          </span>
          <div className="file-picker-name">
            <strong title={file.name}>{file.name}</strong>
            <small>{formatFileSize(file.size)}</small>
          </div>
          <button
            type="button"
            className="icon-button"
            title={'移除 ' + file.name}
            aria-label={'移除 ' + file.name}
            disabled={disabled}
            onClick={() => {
              setError('')
              onChange(files.filter((_, i) => i !== index))
            }}
          >
            <X size={16} />
          </button>
        </div>
      ))}
      {error && (
        <small className="file-picker-error" role="alert">
          {error}
        </small>
      )}
    </div>
  )
}
