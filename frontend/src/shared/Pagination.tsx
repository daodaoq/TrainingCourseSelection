import { ChevronLeft, ChevronRight } from 'lucide-react'

export interface PageResult<T> {
  items: T[]
  total: number
  page: number
  size: number
  totalPages: number
}

export function Pagination({
  page,
  totalPages,
  total,
  onChange,
}: {
  page: number
  totalPages: number
  total: number
  onChange: (page: number) => void
}) {
  if (totalPages <= 1) return null
  const visible = Array.from(
    { length: Math.min(5, totalPages) },
    (_, i) => Math.max(1, Math.min(page - 2, totalPages - 4)) + i,
  )
  return (
    <div className="pagination">
      <span>共 {total} 条记录</span>
      <div className="pagination-buttons">
        <button
          className="button secondary"
          disabled={page <= 1}
          onClick={() => onChange(page - 1)}
        >
          <ChevronLeft size={16} />
        </button>
        {visible.map((number) => (
          <button
            key={number}
            className={'pill ' + (number === page ? 'selected' : '')}
            onClick={() => onChange(number)}
          >
            {number}
          </button>
        ))}
        <button
          className="button secondary"
          disabled={page >= totalPages}
          onClick={() => onChange(page + 1)}
        >
          <ChevronRight size={16} />
        </button>
      </div>
    </div>
  )
}
