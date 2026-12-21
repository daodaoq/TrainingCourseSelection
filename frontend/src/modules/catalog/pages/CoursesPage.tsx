import { Search, SlidersHorizontal } from 'lucide-react'
import { useState } from 'react'
import { api, query } from '../../../shared/api'
import { Pagination, type PageResult } from '../../../shared/Pagination'
import type { Course } from '../../../shared/types'
import { Empty, LoadState } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { CatalogCourseCard } from '../components/CatalogCourseCard'
import { LibraryIllustration } from '../../../shared/illustrations/LibraryIllustration'

export function CoursesPage() {
  const [keyword, setKeyword] = useState('')
  const [category, setCategory] = useState('')
  const [level, setLevel] = useState('')
  const [page, setPage] = useState(1)
  const [sort, setSort] = useState('default')
  const request = useRequest(
    () =>
      api<PageResult<Course>>(
        '/courses/page' + query({ keyword, category, level, page, size: 12, sort }),
      ),
    [keyword, category, level, page, sort],
  )
  const cats = useRequest(() => api<string[]>('/courses/categories'))
  function reset() {
    setKeyword('')
    setCategory('')
    setLevel('')
    setSort('default')
    setPage(1)
  }
  return (
    <div className="catalog-page">
      <header className="catalog-banner">
        <div>
          <span className="workspace-kicker">COURSE LIBRARY</span>
          <h1>课程中心</h1>
          <p>找到与你的职业目标相符的课程，开始下一段学习。</p>
        </div>
        <div className="catalog-banner-art">
          <LibraryIllustration />
        </div>
      </header>
      <div className="catalog-shell">
        <aside className="catalog-filter">
          <div className="catalog-filter-heading">
            <div>
              <SlidersHorizontal size={18} />
              <strong>筛选课程</strong>
            </div>
            <button onClick={reset} className="text-link">
              重置
            </button>
          </div>
          <div className="catalog-category-list">
            <span>课程分类</span>
            {['', ...(cats.data || [])].map((c) => (
              <button
                key={c}
                className={category === c ? 'selected' : ''}
                onClick={() => {
                  setCategory(c)
                  setPage(1)
                }}
              >
                {c || '全部课程'}
                <span className="catalog-category-dot" />
              </button>
            ))}
          </div>
          <div className="catalog-category-list">
            <span>难度等级</span>
            {['', '入门', '进阶'].map((c) => (
              <button
                key={c}
                className={level === c ? 'selected' : ''}
                onClick={() => {
                  setLevel(c)
                  setPage(1)
                }}
              >
                {c || '不限难度'}
                <span className="catalog-category-dot" />
              </button>
            ))}
          </div>
        </aside>
        <section className="catalog-results">
          <div className="catalog-search-row">
            <div className="search-input">
              <Search size={20} />
              <input
                aria-label="搜索课程"
                value={keyword}
                placeholder="搜索课程名称、技能关键词…"
                onChange={(e) => {
                  setKeyword(e.target.value)
                  setPage(1)
                }}
              />
            </div>
            <select
              aria-label="课程排序"
              value={sort}
              onChange={(e) => {
                setSort(e.target.value)
                setPage(1)
              }}
            >
              <option value="default">默认排序</option>
              <option value="price_asc">价格从低到高</option>
              <option value="price_desc">价格从高到低</option>
              <option value="hours_desc">学时从多到少</option>
            </select>
          </div>
          <div className="catalog-results-heading">
            <div>
              <h2>{category || '全部课程'}</h2>
              <span>{request.data?.total ?? 0} 门课程</span>
            </div>
            {level && <span className="tag">{level}</span>}
          </div>
          <LoadState {...request} retry={request.refresh}>
            {request.data?.items.length ? (
              <div className="catalog-card-grid">
                {request.data.items.map((c) => (
                  <CatalogCourseCard course={c} key={c.id} />
                ))}
              </div>
            ) : (
              <div className="panel">
                <Empty title="未找到相关课程" />
              </div>
            )}
            {request.data && <Pagination {...request.data} onChange={setPage} />}
          </LoadState>
        </section>
      </div>
    </div>
  )
}
