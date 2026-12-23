import { Camera, RotateCcw } from 'lucide-react'
import { useRef, useState } from 'react'
import { api, message } from '../../../shared/api'
import { Avatar } from '../../../shared/Avatar'
import { HelpTip } from '../../../shared/HelpTip'
import { useToast } from '../../../shared/ui'
import { useAuth } from '../context/AuthContext'

export function AvatarEditor() {
  const { user, refresh } = useAuth()
  const toast = useToast()
  const input = useRef<HTMLInputElement>(null)
  const [busy, setBusy] = useState(false)

  async function upload(file?: File) {
    if (!file) return
    if (file.size > 2 * 1024 * 1024) {
      toast('头像图片不能超过 2 MB', 'error')
      return
    }
    if (file.type && !['image/png', 'image/jpeg'].includes(file.type)) {
      toast('请选择 PNG 或 JPEG 图片', 'error')
      return
    }
    setBusy(true)
    try {
      const body = new FormData()
      body.append('file', file)
      const response = await fetch('/api/account/avatar', {
        method: 'POST',
        body,
        credentials: 'same-origin',
      })
      if (!response.ok) {
        const error = await response.json().catch(() => null)
        throw new Error(error?.message || '头像上传失败')
      }
      await refresh()
      toast('头像已更新')
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }

  async function reset() {
    setBusy(true)
    try {
      await api('/account/avatar', { method: 'DELETE' })
      await refresh()
      toast('已恢复默认头像')
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="avatar-editor">
      <Avatar user={user} large />
      <input
        type="file"
        ref={input}
        accept="image/png,image/jpeg"
        aria-label="选择头像图片"
        className="avatar-file-input"
        disabled={busy}
        onChange={(event) => {
          const file = event.currentTarget.files?.[0]
          event.currentTarget.value = ''
          void upload(file)
        }}
      />
      <div className="avatar-actions">
        <button
          type="button"
          className="button secondary"
          disabled={busy}
          onClick={() => input.current?.click()}
        >
          <Camera size={16} /> {busy ? '处理中…' : '更换头像'}
        </button>
        <HelpTip label="头像上传说明">
          支持 PNG 和 JPEG，最大 2 MB，图片会居中裁剪为正方形。
        </HelpTip>
      </div>
      {user?.avatarUrl && (
        <button
          type="button"
          className="button text avatar-reset"
          disabled={busy}
          onClick={() => void reset()}
        >
          <RotateCcw size={14} /> 恢复默认头像
        </button>
      )}
    </div>
  )
}
