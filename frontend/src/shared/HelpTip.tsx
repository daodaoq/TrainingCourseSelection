import { CircleHelp } from 'lucide-react'
import { useEffect, useId, useLayoutEffect, useRef, useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'

type Position = { top: number; left: number }

export function HelpTip({ children, label = '说明' }: { children: ReactNode; label?: string }) {
  const id = useId()
  const trigger = useRef<HTMLButtonElement>(null)
  const popup = useRef<HTMLDivElement>(null)
  const hoverTimer = useRef<number | undefined>(undefined)
  const [hovered, setHovered] = useState(false)
  const [pinned, setPinned] = useState(false)
  const [position, setPosition] = useState<Position>()
  const open = hovered || pinned

  function cancelHoverTimer() {
    window.clearTimeout(hoverTimer.current)
  }

  function enter() {
    cancelHoverTimer()
    setHovered(true)
  }

  function leave() {
    cancelHoverTimer()
    hoverTimer.current = window.setTimeout(() => setHovered(false), 180)
  }

  function close() {
    cancelHoverTimer()
    setHovered(false)
    setPinned(false)
  }

  useEffect(() => () => window.clearTimeout(hoverTimer.current), [])

  useLayoutEffect(() => {
    if (!open) {
      setPosition(undefined)
      return
    }

    function place() {
      const anchor = trigger.current?.getBoundingClientRect()
      const panel = popup.current?.getBoundingClientRect()
      if (!anchor || !panel) return
      const margin = 10
      const below = anchor.bottom + 8
      const top =
        below + panel.height <= window.innerHeight - margin
          ? below
          : Math.max(margin, anchor.top - panel.height - 8)
      const left = Math.max(
        margin,
        Math.min(
          anchor.left + anchor.width / 2 - panel.width / 2,
          window.innerWidth - panel.width - margin,
        ),
      )
      setPosition({ top, left })
    }

    place()
    window.addEventListener('resize', place)
    window.addEventListener('scroll', place, true)
    return () => {
      window.removeEventListener('resize', place)
      window.removeEventListener('scroll', place, true)
    }
  }, [open, children])

  useEffect(() => {
    if (!open) return
    function outside(event: PointerEvent) {
      const target = event.target
      if (
        target instanceof Node &&
        !trigger.current?.contains(target) &&
        !popup.current?.contains(target)
      ) {
        close()
      }
    }
    function escape(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        event.stopPropagation()
        close()
      }
    }
    document.addEventListener('pointerdown', outside)
    document.addEventListener('keydown', escape, true)
    return () => {
      document.removeEventListener('pointerdown', outside)
      document.removeEventListener('keydown', escape, true)
    }
  }, [open])

  return (
    <>
      <button
        ref={trigger}
        type="button"
        className="help-tip-trigger"
        aria-label={'查看' + label}
        aria-expanded={open}
        aria-controls={open ? id : undefined}
        aria-describedby={open ? id : undefined}
        onPointerEnter={(event) => {
          if (event.pointerType === 'mouse') enter()
        }}
        onPointerLeave={leave}
        onClick={() => {
          if (pinned) close()
          else setPinned(true)
        }}
      >
        <CircleHelp size={17} strokeWidth={1.8} aria-hidden="true" />
      </button>
      {open &&
        createPortal(
          <div
            id={id}
            ref={popup}
            role="note"
            className="help-tip-popup"
            style={position ? { top: position.top, left: position.left } : { visibility: 'hidden' }}
            onPointerEnter={enter}
            onPointerLeave={leave}
          >
            {children}
          </div>,
          document.body,
        )}
    </>
  )
}

export function HeadingWithHelp({
  as: Heading = 'h2',
  children,
  help,
  label,
}: {
  as?: 'h1' | 'h2' | 'h3' | 'h4'
  children: ReactNode
  help?: ReactNode
  label?: string
}) {
  if (!help) return <Heading>{children}</Heading>
  return (
    <div className="heading-with-help">
      <Heading>{children}</Heading>
      <HelpTip label={label}>{help}</HelpTip>
    </div>
  )
}
