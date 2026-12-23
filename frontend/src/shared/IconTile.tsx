import type { ReactNode } from 'react'

export function IconTile({
  children,
  tone = 'blue',
  size = 'small',
}: {
  children: ReactNode
  tone?: 'blue' | 'green' | 'amber'
  size?: 'small' | 'medium' | 'large'
}) {
  return (
    <span className={'icon-tile icon-tile-' + size} data-tone={tone} aria-hidden="true">
      {children}
    </span>
  )
}
