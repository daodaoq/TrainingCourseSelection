import { ArrowLeft, BookOpenCheck, ClipboardList, FolderOpen, Star, Users } from 'lucide-react'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { AdminTable } from '../../../shared/AdminTable'
import { Badge, CourseIcon, LoadState, PageHeader } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { TeachingPlanEditor } from '../../teaching/components/TeachingPlanEditor'
import { teacherApi } from '../api'
import { ExamResults } from '../components/ExamResults'
import { TeacherReviews } from '../../evaluation/components/TeacherReviews'

export function TeacherClassPage() {
  const { id } = useParams()
  const classId = Number(id)
  const detail = useRequest(() => teacherApi.detail(classId), [classId])
  const [tab, setTab] = useState<'plan' | 'students' | 'exam' | 'reviews'>('plan')
  const data = detail.data
  return (
    <>
      <Link className="text-link teacher-back" to="/teacher">
        <ArrowLeft size={16} /> 返回授课班级
      </Link>
      <LoadState {...detail} retry={detail.refresh}>
        {data && (
          <>
            <PageHeader
              title={data.trainingClass.name}
              meta={
                data.trainingClass.courseTitle +
                ' · ' +
                data.trainingClass.startDate +
                ' 至 ' +
                data.trainingClass.endDate
              }
              action={
                <div className="button-group">
                  <Badge status={data.trainingClass.status} />
                  <Link className="button secondary" to={'/teacher/resources?classId=' + classId}>
                    <FolderOpen size={16} /> 班级资源
                  </Link>
                </div>
              }
            />
            <section className="panel teacher-class-summary">
              <CourseIcon
                icon={data.trainingClass.icon}
                color={data.trainingClass.color}
                size="large"
              />
              <div>
                <strong>
                  {data.trainingClass.instructor} · {data.trainingClass.format}
                </strong>
                <p className="muted">
                  {data.trainingClass.schedule} · {data.trainingClass.location}
                </p>
              </div>
              <div className="teacher-summary-count">
                <Users size={19} /> {data.students.length} 位学员
              </div>
            </section>
            <div className="teacher-section-tabs" aria-label="班级教学模块">
              {(
                [
                  ['plan', '教学计划与作业', BookOpenCheck],
                  ['students', '学员名册', Users],
                  ['exam', '考试成绩', ClipboardList],
                  ['reviews', '质量反馈', Star],
                ] as const
              ).map(([key, label, Icon]) => (
                <button
                  key={key}
                  className={tab === key ? 'selected' : ''}
                  onClick={() => setTab(key)}
                >
                  <Icon size={18} />
                  {label}
                </button>
              ))}
            </div>
            {tab === 'plan' && (
              <TeachingPlanEditor
                classInfo={data.trainingClass}
                plan={{ ...detail, data: data.plan }}
                resourcePath={'/teacher/classes/' + classId}
                submissionPath="/teacher/submissions"
                key={classId}
              />
            )}
            {tab === 'students' && (
              <AdminTable
                headers={['学员', '联系方式', '学习进度', '学习状态']}
                count={data.students.length}
              >
                {data.students.map((s) => (
                  <tr key={s.studentId}>
                    <td>
                      <div className="table-course">
                        <span className="avatar">{s.displayName[0]}</span>
                        <div>
                          <strong>{s.displayName}</strong>
                          <small>#{s.studentId}</small>
                        </div>
                      </div>
                    </td>
                    <td>
                      {s.phone}
                      <small>{s.email}</small>
                    </td>
                    <td>
                      <div className="teacher-progress">
                        <progress value={s.progress} max={100} />
                        <span>{s.progress}%</span>
                      </div>
                    </td>
                    <td>
                      <Badge status={s.learningStatus} />
                    </td>
                  </tr>
                ))}
              </AdminTable>
            )}
            {tab === 'exam' && <ExamResults classId={classId} papers={data.exams} />}
            {tab === 'reviews' && <TeacherReviews classId={classId} />}
          </>
        )}
      </LoadState>
    </>
  )
}
