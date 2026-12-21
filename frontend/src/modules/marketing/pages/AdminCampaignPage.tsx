import { Gift, Pencil, Plus } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { api, dateTime, message, money } from '../../../shared/api'
import type { Course } from '../../../shared/types'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { marketingApi } from '../api'
import type { Campaign, CampaignView } from '../types'
type Form = Omit<Campaign, 'id' | 'status' | 'claimedCount'>
export function AdminCampaignPage() {
  const r = useRequest(marketingApi.adminCampaigns),
    courses = useRequest(() => api<Course[]>('/admin/courses')),
    toast = useToast()
  const [form, setForm] = useState<Form>(),
    [id, setId] = useState<number>(),
    [busy, setBusy] = useState(false),
    [operation, setOperation] = useState<CampaignView>()
  function edit(c?: Campaign) {
    setId(c?.id)
    if (c) {
      const { id, status, claimedCount, ...rest } = c
      setForm(rest)
    } else
      setForm({
        title: '',
        description: '',
        discountType: 'FIXED',
        discountValue: 100,
        minSpend: 1000,
        courseId: undefined,
        totalStock: 50,
        startAt: new Date().toISOString().slice(0, 16),
        endAt: new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 16),
      })
  }
  async function save(e: FormEvent) {
    e.preventDefault()
    if (!form) return
    setBusy(true)
    try {
      await marketingApi.save(id, form)
      setForm(undefined)
      r.refresh()
      toast('优惠活动已保存')
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  async function change() {
    if (!operation) return
    try {
      await marketingApi.change(operation.campaign.id, operation.campaign.status !== 'ACTIVE')
      toast('活动状态已更新')
      setOperation(undefined)
      r.refresh()
    } catch (e) {
      toast(message(e), 'error')
    }
  }
  const campaigns = r.data || []
  return (
    <>
      <PageHeader
        title="优惠活动管理"
        description="配置满减券、折扣券、适用课程、有效期和领取库存。"
        action={
          <button className="button primary" onClick={() => edit()}>
            <Plus size={17} /> 新增活动
          </button>
        }
      />
      <div className="learning-stats">
        <div className="stat-card">
          <span className="stat-icon blue">
            <Gift size={22} />
          </span>
          <div>
            <span>活动总数</span>
            <strong>{campaigns.length}</strong>
          </div>
        </div>
        <div className="stat-card">
          <span className="stat-icon purple">
            <Gift size={22} />
          </span>
          <div>
            <span>已激活活动</span>
            <strong>{campaigns.filter((c) => c.campaign.status === 'ACTIVE').length}</strong>
          </div>
        </div>
        <div className="stat-card">
          <span className="stat-icon green">
            <Gift size={22} />
          </span>
          <div>
            <span>累计已领取</span>
            <strong>{campaigns.reduce((n, c) => n + c.campaign.claimedCount, 0)}</strong>
          </div>
        </div>
      </div>
      <LoadState {...r} retry={r.refresh}>
        <AdminTable
          headers={['活动名称', '优惠规则', '适用范围', '库存', '有效期', '状态', '操作']}
          count={campaigns.length}
        >
          {campaigns.map((v) => (
            <tr key={v.campaign.id}>
              <td>
                <strong>{v.campaign.title}</strong>
                <small>{v.campaign.description}</small>
              </td>
              <td>
                {v.campaign.discountType === 'FIXED'
                  ? money(v.campaign.discountValue) + ' 满减'
                  : v.campaign.discountValue + '% 优惠'}
                <small>门槛 {money(v.campaign.minSpend)}</small>
              </td>
              <td>{v.courseTitle}</td>
              <td>
                {v.campaign.claimedCount} / {v.campaign.totalStock}
                <small>剩余 {v.remaining}</small>
              </td>
              <td>
                {dateTime(v.campaign.startAt)}
                <small>至 {dateTime(v.campaign.endAt)}</small>
              </td>
              <td>
                <span className={'badge ' + (v.campaign.status === 'ACTIVE' ? 'open' : 'pending')}>
                  {v.campaign.status === 'ACTIVE'
                    ? '已激活'
                    : v.campaign.status === 'DRAFT'
                      ? '草稿'
                      : '暂停'}
                </span>
              </td>
              <td>
                <div className="button-group">
                  <button className="button secondary" onClick={() => edit(v.campaign)}>
                    <Pencil size={14} /> 编辑
                  </button>
                  <button className="button secondary" onClick={() => setOperation(v)}>
                    {v.campaign.status === 'ACTIVE' ? '暂停' : '激活'}
                  </button>
                </div>
              </td>
            </tr>
          ))}
        </AdminTable>
      </LoadState>
      {form && (
        <Modal
          title={id ? '编辑优惠活动' : '新增优惠活动'}
          onClose={() => setForm(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setForm(undefined)}>
                取消
              </button>
              <button className="button primary" type="submit" form="campaign-form" disabled={busy}>
                保存活动
              </button>
            </>
          }
        >
          <form className="admin-form" id="campaign-form" onSubmit={save}>
            <label>
              活动名称
              <input
                required
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
              />
            </label>
            <label>
              活动描述
              <textarea
                required
                rows={3}
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
              />
            </label>
            <div className="form-two">
              <label>
                优惠类型
                <select
                  value={form.discountType}
                  onChange={(e) =>
                    setForm({ ...form, discountType: e.target.value as Campaign['discountType'] })
                  }
                >
                  <option value="FIXED">固定满减</option>
                  <option value="PERCENT">百分比折扣</option>
                </select>
              </label>
              <label>
                优惠数值
                <input
                  required
                  type="number"
                  min={0.01}
                  step=".01"
                  value={form.discountValue}
                  onChange={(e) => setForm({ ...form, discountValue: +e.target.value })}
                />
              </label>
            </div>
            <div className="form-two">
              <label>
                最低消费金额
                <input
                  required
                  type="number"
                  min={0}
                  step=".01"
                  value={form.minSpend}
                  onChange={(e) => setForm({ ...form, minSpend: +e.target.value })}
                />
              </label>
              <label>
                总库存
                <input
                  required
                  type="number"
                  min={1}
                  value={form.totalStock}
                  onChange={(e) => setForm({ ...form, totalStock: +e.target.value })}
                />
              </label>
            </div>
            <label>
              适用课程
              <select
                value={form.courseId || ''}
                onChange={(e) =>
                  setForm({ ...form, courseId: e.target.value ? +e.target.value : undefined })
                }
              >
                <option value="">全部课程</option>
                {courses.data?.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.title}
                  </option>
                ))}
              </select>
            </label>
            <div className="form-two">
              <label>
                开始日期
                <input
                  type="datetime-local"
                  required
                  value={form.startAt.slice(0, 16)}
                  onChange={(e) => setForm({ ...form, startAt: e.target.value })}
                />
              </label>
              <label>
                结束日期
                <input
                  type="datetime-local"
                  required
                  value={form.endAt.slice(0, 16)}
                  onChange={(e) => setForm({ ...form, endAt: e.target.value })}
                />
              </label>
            </div>
          </form>
        </Modal>
      )}
      {operation && (
        <Modal
          title="确认优惠活动状态"
          onClose={() => setOperation(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setOperation(undefined)}>
                取消
              </button>
              <button className="button primary" onClick={change}>
                确认
              </button>
            </>
          }
        >
          <p>
            {operation.campaign.title} ·{' '}
            {operation.campaign.status === 'ACTIVE'
              ? '暂停后不再接受新的领券，已发券仍可使用。'
              : '激活后学员可在有效期内领取。'}
          </p>
        </Modal>
      )}
    </>
  )
}
