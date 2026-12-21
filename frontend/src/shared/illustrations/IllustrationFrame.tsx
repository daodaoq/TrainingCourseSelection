import type { ReactNode } from 'react'

export function IllustrationFrame({
  children,
  className = '',
  viewBox = '0 0 320 240',
}: {
  children: ReactNode
  className?: string
  viewBox?: string
}) {
  return (
    <svg
      className={'line-illustration ' + className}
      viewBox={viewBox}
      fill="none"
      aria-hidden="true"
      xmlns="http://www.w3.org/2000/svg"
    >
      <g stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round">
        {children}
      </g>
    </svg>
  )
}
