import { useState } from 'react'
import type { Profile } from './types'

export function Avatar({
  user,
  large = false,
}: {
  user?: Pick<Profile, 'displayName' | 'avatarUrl'> | null
  large?: boolean
}) {
  const [failedUrl, setFailedUrl] = useState<string>()
  const url = user?.avatarUrl || undefined
  return (
    <span className={'avatar' + (large ? ' account-big-avatar' : '')} aria-hidden="true">
      {url && failedUrl !== url ? (
        <img src={url} alt="" onError={() => setFailedUrl(url)} />
      ) : (
        user?.displayName.slice(0, 1) || '?'
      )}
    </span>
  )
}
