import {
  BookOpen,
  Download,
  Eye,
  FileText,
  FolderOpen,
  Pencil,
  Plus,
  Trash2,
  Video,
} from 'lucide-react'
import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useAuth } from '../../auth/context/AuthContext'
import { dateTime, message } from '../../../shared/api'
import { AdminTable } from '../../../shared/AdminTable'
import { IconTile } from '../../../shared/IconTile'
import { Pagination } from '../../../shared/Pagination'
import { Empty, LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { resourceApi, resourceEndpoint } from '../api'
import { ResourceEditor } from '../components/ResourceEditor'
import { categoryLabels, stateLabels, fileSize, type CourseResource } from '../types'

export function CourseResourcePage() {
  const { user } = useAuth()
  const administrator = user?.role === 'ADMIN'
  const teacher = user?.role === 'TEACHER'
  const staff = administrator || teacher
  const endpoint = resourceEndpoint(user?.role)
  const client = resourceApi(endpoint)
  const toast = useToast()
  const [params, setParams] = useSearchParams()
  const courseId = Number(params.get('courseId')) || 0
  const classId = Number(params.get('classId')) || 0
  const lessonId = Number(params.get('lessonId')) || 0
  const [keyword, setKeyword] = useState('')
  const [state, setState] = useState('')
  const [page, setPage] = useState(1)
  const [editor, setEditor] = useState<{ existing?: CourseResource }>()
  const [operation, setOperation] = useState<{
    row: CourseResource
    type: 'publish' | 'withdraw' | 'remove'
  }>()
  const [busy, setBusy] = useState(false)
  const options = useRequest(client.options, [endpoint])
  const lessons = useRequest(
    () => (classId ? client.lessons(classId) : Promise.resolve([])),
    [classId, endpoint],
  )
  const request = useRequest(
    () =>
      client.list({
        courseId: courseId || undefined,
        classId: classId || undefined,
        lessonId: lessonId || undefined,
        keyword,
        state,
        page,
      }),
    [endpoint, courseId, classId, lessonId, keyword, state, page],
  )
  const rows = request.data?.items || []

  function changeScope(key: 'courseId' | 'classId' | 'lessonId', value: string) {
    const next = new URLSearchParams(params)
    if (value) next.set(key, value)
    else next.delete(key)
    if (key === 'courseId') {
      next.delete('classId')
      next.delete('lessonId')
    }
    if (key === 'classId') next.delete('lessonId')
    setParams(next)
    setPage(1)
  }
  async function confirm() {
    if (!operation) return
    setBusy(true)
    try {
      await client[operation.type](operation.row.id)
      toast(
        operation.type === 'publish'
          ? '资源已发布'
          : operation.type === 'withdraw'
            ? '资源已撤回'
            : '资源已删除',
      )
      setOperation(undefined)
      request.refresh()
    } catch (error) {
      toast(message(error), 'error')
    } finally {
      setBusy(false)
    }
  }

  function links(row: CourseResource) {
    return (
      <div className="button-group resource-actions">
        {row.previewable && (
          <a
            className="button secondary"
            href={'/api' + endpoint + '/' + row.id + '/preview'}
            target="_blank"
            rel="noreferrer"
            onClick={() => setTimeout(request.refresh, 700)}
          >
            <Eye size={15} /> 预览
          </a>
        )}
        <a
          className="button secondary"
          href={'/api' + endpoint + '/' + row.id + '/download'}
          onClick={() => setTimeout(request.refresh, 700)}
        >
          <Download size={15} /> 下载
        </a>
        {row.manageable && row.state !== 'PUBLISHED' && (
          <>
            <button className="button secondary" onClick={() => setEditor({ existing: row })}>
              <Pencil size={15} /> 编辑
            </button>
            <button
              className="button primary"
              onClick={() => setOperation({ row, type: 'publish' })}
            >
              发布
            </button>
            <button
              className="button text danger"
              onClick={() => setOperation({ row, type: 'remove' })}
            >
              <Trash2 size={15} /> 删除
            </button>
          </>
        )}
        {row.manageable && row.state === 'PUBLISHED' && (
          <button
            className="button secondary"
            onClick={() => setOperation({ row, type: 'withdraw' })}
          >
            撤回
          </button>
        )}
      </div>
    )
  }
  const actionTitle =
    operation?.type === 'publish'
      ? '发布资源'
      : operation?.type === 'withdraw'
        ? '撤回资源'
        : '删除资源'

  return (
    <div className="resource-page">
      <PageHeader
        title={staff ? '课程资源管理' : '课程资源'}
        description={
          staff
            ? '按课程、班级或课时发布教学资料。只有符合报名权限的学员才能访问已发布资源。'
            : '显示已报名课程中的已发布资料。可在线预览，或下载对应课件。'
        }
        action={
          staff && (
            <button
              className="button primary"
              disabled={!options.data?.courses.length}
              onClick={() => setEditor({})}
            >
              <Plus size={18} /> 上传资源
            </button>
          )
        }
      />
      <div className="panel resource-library-heading">
        <IconTile size="large">
          <FolderOpen size={25} />
        </IconTile>
        <div>
          <h2>{staff ? '教学资源库' : '我的课程资料'}</h2>
          <small>{request.data?.total || 0} 份资源</small>
        </div>
      </div>
      <div className="filter-panel resource-filters">
        <input
          aria-label="搜索资源"
          placeholder="搜索资源名称"
          value={keyword}
          onChange={(e) => {
            setKeyword(e.target.value)
            setPage(1)
          }}
        />
        <select
          aria-label="筛选课程"
          value={courseId || ''}
          onChange={(e) => changeScope('courseId', e.target.value)}
        >
          <option value="">全部课程</option>
          {options.data?.courses.map((c) => (
            <option key={c.id} value={c.id}>
              {c.title}
            </option>
          ))}
        </select>
        <select
          aria-label="筛选班级"
          value={classId || ''}
          onChange={(e) => changeScope('classId', e.target.value)}
        >
          <option value="">全部班级</option>
          {options.data?.classes
            .filter((c) => !courseId || c.courseId === courseId)
            .map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
        </select>
        {classId !== 0 && (
          <select
            aria-label="筛选课时"
            value={lessonId || ''}
            onChange={(e) => changeScope('lessonId', e.target.value)}
          >
            <option value="">全部课时</option>
            {lessons.data?.map((l) => (
              <option key={l.id} value={l.id}>
                {l.title}
              </option>
            ))}
          </select>
        )}
        {staff && (
          <select
            aria-label="筛选状态"
            value={state}
            onChange={(e) => {
              setState(e.target.value)
              setPage(1)
            }}
          >
            <option value="">全部状态</option>
            {Object.entries(stateLabels).map(([key, label]) => (
              <option key={key} value={key}>
                {label}
              </option>
            ))}
          </select>
        )}
      </div>
      <LoadState {...request} retry={request.refresh}>
        {staff ? (
          <AdminTable
            headers={['资源', '课程 / 班级 / 课时', '发布状态', '访问学员', '操作']}
            count={request.data?.total || 0}
          >
            {rows.map((row) => (
              <tr key={row.id}>
                <td>
                  <div className="table-course">
                    <IconTile size="medium">
                      {row.category === 'VIDEO' ? <Video size={19} /> : <FileText size={19} />}
                    </IconTile>
                    <div>
                      <strong>{row.title}</strong>
                      <small>
                        #{row.id} · {categoryLabels[row.category]} · {fileSize(row.sizeBytes)}
                      </small>
                      <small>{row.fileName}</small>
                    </div>
                  </div>
                </td>
                <td>
                  {row.courseTitle}
                  <small>
                    {row.className}
                    {row.lessonTitle && ' · ' + row.lessonTitle}
                  </small>
                </td>
                <td>
                  <span
                    className={
                      'badge ' +
                      (row.state === 'PUBLISHED'
                        ? 'open'
                        : row.state === 'DRAFT'
                          ? 'pending'
                          : 'ended')
                    }
                  >
                    {stateLabels[row.state]}
                  </span>
                </td>
                <td>{row.manageable ? row.readers + ' 人' : '—'}</td>
                <td>{links(row)}</td>
              </tr>
            ))}
          </AdminTable>
        ) : rows.length ? (
          <div className="resource-cards">
            {rows.map((row) => (
              <article className="panel resource-card" key={row.id}>
                <div className="resource-card-top">
                  <IconTile size="large">
                    {row.category === 'VIDEO' ? <Video size={24} /> : <BookOpen size={24} />}
                  </IconTile>
                  {row.accessed && <span className="badge open">已访问</span>}
                </div>
                <div>
                  <span className="tag">{categoryLabels[row.category]}</span>
                  <h3>{row.title}</h3>
                  <p className="muted">
                    {row.courseTitle} · {row.className}
                    {row.lessonTitle && ' · ' + row.lessonTitle}
                  </p>
                  {row.description && <p>{row.description}</p>}
                </div>
                <small>
                  {row.fileName} · {fileSize(row.sizeBytes)} ·{' '}
                  {dateTime(row.publishedAt || row.createdAt)}
                </small>
                {links(row)}
              </article>
            ))}
          </div>
        ) : (
          <div className="panel">
            <Empty title="暂无已发布的课程资料" />
          </div>
        )}
        {request.data && <Pagination {...request.data} onChange={setPage} />}
      </LoadState>
      {editor && options.data && (
        <ResourceEditor
          endpoint={endpoint}
          teacher={teacher}
          options={options.data}
          existing={editor.existing}
          initialCourse={
            courseId || options.data.classes.find((c) => c.id === classId)?.courseId || undefined
          }
          initialClass={classId || undefined}
          onClose={() => setEditor(undefined)}
          onSaved={() => {
            setEditor(undefined)
            setPage(1)
            request.refresh()
          }}
        />
      )}
      {operation && (
        <Modal
          title={actionTitle}
          onClose={() => {
            if (!busy) setOperation(undefined)
          }}
          footer={
            <>
              <button
                className="button secondary"
                disabled={busy}
                onClick={() => setOperation(undefined)}
              >
                取消
              </button>
              <button
                className={operation.type === 'remove' ? 'button danger-button' : 'button primary'}
                disabled={busy}
                onClick={confirm}
              >
                确认{actionTitle}
              </button>
            </>
          }
        >
          <h3>{operation.row.title}</h3>
          <p className="notice">
            {operation.type === 'publish'
              ? '发布后对应课程或班级已报名学员可在线查看和下载。'
              : operation.type === 'withdraw'
                ? '撤回后学员将立即失去访问权限。'
                : '删除后将清理对应 MinIO 文件，不能恢复。'}
          </p>
        </Modal>
      )}
    </div>
  )
}
