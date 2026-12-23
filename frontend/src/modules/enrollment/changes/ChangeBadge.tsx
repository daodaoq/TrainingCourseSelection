import { changeStates, type OrderChange } from './types'

export function ChangeBadge({ status }: { status: OrderChange['status'] }) {
  const tone = {
    PENDING: 'pending',
    APPROVED: 'completed',
    REJECTED: 'ended',
    WITHDRAWN: 'cancelled',
  }[status]
  return (
    <span className={'badge ' + tone}>
      <span className="badge-dot" />
      {changeStates[status]}
    </span>
  )
}
