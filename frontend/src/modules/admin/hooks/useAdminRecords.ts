import { useEffect, useState } from 'react'
import { api, query } from '../../../shared/api'
import type { PageResult } from '../../../shared/Pagination'
import { useRequest } from '../../../shared/useRequest'

export function useAdminRecords<T>(path: string) {
  const [keyword, setKeyword] = useState('')
  const [filter, setFilter] = useState({ keyword: '', status: '', page: 1 })
  // Keep text input responsive without issuing a new request for every keystroke.
  useEffect(() => {
    const timer = setTimeout(() => {
      setFilter((current) =>
        current.keyword === keyword.trim()
          ? current
          : { ...current, keyword: keyword.trim(), page: 1 },
      )
    }, 250)
    return () => clearTimeout(timer)
  }, [keyword])

  const request = useRequest(
    () => api<PageResult<T>>(path + query({ ...filter, size: 20 })),
    [path, filter],
  )
  useEffect(() => {
    if (!request.loading && !request.error && request.data?.page === filter.page) {
      const lastPage = Math.max(1, request.data.totalPages)
      if (filter.page > lastPage) {
        setFilter((current) => ({ ...current, page: lastPage }))
      }
    }
  }, [request.loading, request.error, request.data, filter.page])

  const setPage = (page: number) => setFilter((current) => ({ ...current, page }))
  const setStatus = (status: string) => setFilter((current) => ({ ...current, status, page: 1 }))

  return {
    ...request,
    keyword,
    setKeyword,
    status: filter.status,
    setStatus,
    page: filter.page,
    setPage,
  }
}
