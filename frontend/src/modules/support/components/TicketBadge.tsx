import { labels } from './TicketLabels'

export function TicketBadge({ status }: { status: string }) {
  return (
    <span
      className={
        'badge ' +
        (status === 'RESOLVED' ? 'completed' : status === 'IN_PROGRESS' ? 'active' : 'pending')
      }
    >
      <span className="badge-dot" />
      {labels[status] || status}
    </span>
  )
}
