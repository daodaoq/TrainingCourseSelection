import { Search, ShieldCheck, ShieldOff } from 'lucide-react'
import { useState } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { dateTime, message, put } from '../../../shared/api'
import { Pagination } from '../../../shared/Pagination'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useAdminRecords } from '../hooks/useAdminRecords'
interface Account {
  id: number
  username: string
  displayName: string
  email: string
  phone: string
  enabled: boolean
  lastLoginAt?: string
  createdAt?: string
}
export function AdminAccountPage() {
  const r = useAdminRecords<Account>('/admin/accounts/page'),
    [chosen, setChosen] = useState<Account>(),
    [busy, setBusy] = useState(false),
    toast = useToast()
  const rows = r.data?.items || []
  async function change() {
    if (!chosen) return
    setBusy(true)
    try {
      await put('/admin/accounts/' + chosen.id + '/enabled', { enabled: !chosen.enabled })
      toast(chosen.enabled ? '账号已停用' : '账号已启用')
      setChosen(undefined)
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <PageHeader
        title="学员账号管理"
        description="查询学员基础资料、账号状态、注册时间和最近登录；教务可启用或停用账号。"
      />
      <div className="filter-panel inline-filter">
        <div className="search-input">
          <Search size={18} />
          <input
            value={r.keyword}
            onChange={(e) => r.setKeyword(e.target.value)}
            placeholder="搜索姓名、账号、邮箱或电话…"
          />
        </div>
        <span className="muted">共 {r.data?.total || 0} 位学员</span>
      </div>
      <LoadState {...r} retry={r.refresh}>
        <AdminTable
          headers={['学员', '联系方式', '注册时间', '最近登录', '账号状态', '操作']}
          count={rows.length}
        >
          {rows.map((a) => (
            <tr key={a.id}>
              <td>
                <div className="table-course">
                  <span className="avatar">{a.displayName[0]}</span>
                  <div>
                    <strong>{a.displayName}</strong>
                    <small>
                      {a.username} · #{a.id}
                    </small>
                  </div>
                </div>
              </td>
              <td>
                {a.phone}
                <small>{a.email}</small>
              </td>
              <td>{a.createdAt ? dateTime(a.createdAt) : '—'}</td>
              <td>{a.lastLoginAt ? dateTime(a.lastLoginAt) : '—'}</td>
              <td>
                <span className={'badge ' + (a.enabled ? 'open' : 'ended')}>
                  <span className="badge-dot" />
                  {a.enabled ? '启用' : '停用'}
                </span>
              </td>
              <td>
                <button className="button secondary" onClick={() => setChosen(a)}>
                  {a.enabled ? (
                    <>
                      <ShieldOff size={14} /> 停用
                    </>
                  ) : (
                    <>
                      <ShieldCheck size={14} /> 启用
                    </>
                  )}
                </button>
              </td>
            </tr>
          ))}
        </AdminTable>
        {r.data && (
          <Pagination
            page={r.data.page}
            totalPages={r.data.totalPages}
            total={r.data.total}
            onChange={r.setPage}
          />
        )}
      </LoadState>
      {chosen && (
        <Modal
          title={chosen.enabled ? '停用学员账号' : '启用学员账号'}
          onClose={() => setChosen(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setChosen(undefined)}>
                取消
              </button>
              <button className="button primary" disabled={busy} onClick={change}>
                确认
              </button>
            </>
          }
        >
          <p>
            {chosen.displayName}（{chosen.username}）
          </p>
          <div className="notice">
            {chosen.enabled
              ? '停用后该账号无法登录，所有会话立即失效，历史业务数据保留。'
              : '启用后学员可重新登录。'}
          </div>
        </Modal>
      )}
    </>
  )
}
