import { useState } from 'react'
import { api, dateTime } from '../../../shared/api'
import type { AdminPlan, Certificate } from '../../../shared/extendedTypes'
import type { TrainingClass } from '../../../shared/types'
import { PageHeader, LoadState, Empty } from '../../../shared/ui'
import { AdminTable } from '../../../shared/AdminTable'
import { useRequest } from '../../../shared/useRequest'
import { TeachingPlanEditor } from '../../teaching/components/TeachingPlanEditor'

function ClassEditor({ trainingClass }: { trainingClass: TrainingClass }) {
  const plan = useRequest(
    () => api<AdminPlan>('/admin/teaching/classes/' + trainingClass.id),
    [trainingClass.id],
  )
  return (
    <TeachingPlanEditor
      classInfo={trainingClass}
      plan={plan}
      resourcePath="/admin/teaching"
      submissionPath="/admin/teaching/submissions"
    />
  )
}

function CertificateList() {
  const certs = useRequest(() => api<Certificate[]>('/admin/teaching/certificates'))
  return (
    <LoadState {...certs} retry={certs.refresh}>
      <AdminTable
        headers={['证书编号', '学员', '课程', '学时', '发放时间']}
        count={certs.data?.length || 0}
      >
        {certs.data?.map((c) => (
          <tr key={c.id}>
            <td>{c.code}</td>
            <td>{c.studentName}</td>
            <td>{c.courseTitle}</td>
            <td>{c.hours}</td>
            <td>{dateTime(c.issuedAt)}</td>
          </tr>
        ))}
      </AdminTable>
    </LoadState>
  )
}

export function AdminTeaching() {
  const classes = useRequest(() => api<TrainingClass[]>('/admin/classes'))
  const [classId, setClassId] = useState<number>()
  const [section, setSection] = useState<'plan' | 'certificates'>('plan')
  const selected = classes.data?.find((c) => c.id === classId) || classes.data?.[0]
  return (
    <>
      <PageHeader
        title="教学与作业管理"
        description="发布课时、布置作业、批改学员提交并跟踪结业证书。"
      />
      <div className="admin-extended-tabs">
        <button
          className={'pill ' + (section === 'plan' ? 'selected' : '')}
          onClick={() => setSection('plan')}
        >
          班级教学
        </button>
        <button
          className={'pill ' + (section === 'certificates' ? 'selected' : '')}
          onClick={() => setSection('certificates')}
        >
          结业证书
        </button>
      </div>
      {section === 'certificates' ? (
        <CertificateList />
      ) : (
        <LoadState {...classes} retry={classes.refresh}>
          {selected ? (
            <>
              <div className="filter-panel inline-filter">
                <span className="muted">选择管理班级</span>
                <select value={selected.id} onChange={(e) => setClassId(+e.target.value)}>
                  {classes.data?.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name} · #{c.id}
                    </option>
                  ))}
                </select>
                <span className="muted">
                  {selected.startDate} — {selected.endDate}
                </span>
              </div>
              <ClassEditor key={selected.id} trainingClass={selected} />
            </>
          ) : (
            <Empty title="暂无班级" />
          )}
        </LoadState>
      )}
    </>
  )
}
