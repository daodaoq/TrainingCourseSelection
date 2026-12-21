import { useState } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { dateTime } from '../../../shared/api'
import { Empty, LoadState } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import type { PaperView } from '../../assessment/types'
import { teacherApi } from '../api'

function ResultList({ classId, paperId }: { classId: number; paperId: number }) {
  const results = useRequest(() => teacherApi.results(classId, paperId), [classId, paperId])
  return (
    <LoadState {...results} retry={results.refresh}>
      <AdminTable
        headers={['学员', '作答次数', '提交时间', '状态', '成绩', '结果']}
        count={results.data?.length || 0}
      >
        {results.data?.map(({ studentName, attempt }) => (
          <tr key={attempt.id}>
            <td>{studentName}</td>
            <td>第 {attempt.attemptNo} 次</td>
            <td>{attempt.submittedAt ? dateTime(attempt.submittedAt) : '—'}</td>
            <td>
              {{ IN_PROGRESS: '考试中', SUBMITTED: '已提交', EXPIRED: '已超时' }[attempt.status]}
            </td>
            <td>{attempt.score ?? '—'}</td>
            <td>
              {attempt.passed === undefined || attempt.passed === null
                ? '—'
                : attempt.passed
                  ? '通过'
                  : '未通过'}
            </td>
          </tr>
        ))}
      </AdminTable>
    </LoadState>
  )
}
export function ExamResults({ classId, papers }: { classId: number; papers: PaperView[] }) {
  const [paperId, setPaperId] = useState<number>()
  const selected = papers.find((p) => p.paper.id === paperId) || papers[0]
  if (!selected)
    return <Empty title="暂无班级考试" detail="教务管理员发布考试后，即可查看学员成绩。" />
  return (
    <>
      <div className="filter-panel inline-filter">
        <label htmlFor="teacher-paper">选择考试</label>
        <select
          id="teacher-paper"
          value={selected.paper.id}
          onChange={(e) => setPaperId(+e.target.value)}
        >
          {papers.map((p) => (
            <option key={p.paper.id} value={p.paper.id}>
              {p.paper.title}
            </option>
          ))}
        </select>
        <span className="muted">
          满分 {selected.paper.totalScore} · 及格 {selected.paper.passScore}
        </span>
      </div>
      <ResultList classId={classId} paperId={selected.paper.id} key={selected.paper.id} />
    </>
  )
}
