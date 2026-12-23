import { HeadingWithHelp } from '../../../shared/HelpTip'
import { IconTile } from '../../../shared/IconTile'
import { ArrowDownLeft, ArrowUpRight, Eye, FileText, Plus, Wallet } from 'lucide-react'
import { useState } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { dateTime, message, money } from '../../../shared/api'
import { Pagination } from '../../../shared/Pagination'
import { LoadState, Modal, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { financeApi } from '../api'
import { InvoiceBadge, InvoiceDetail } from '../components/InvoiceDetail'
import type { InvoiceView } from '../types'

export function FinancePage() {
  const overview = useRequest(financeApi.overview),
    [tab, setTab] = useState('transactions'),
    [page, setPage] = useState(1),
    [type, setType] = useState(''),
    toast = useToast()
  const transactions = useRequest(() => financeApi.transactions(page, type), [page, type])
  const [apply, setApply] = useState(false),
    [orderId, setOrderId] = useState(''),
    [title, setTitle] = useState(''),
    [titleType, setTitleType] = useState('PERSONAL'),
    [taxNo, setTaxNo] = useState(''),
    [email, setEmail] = useState(''),
    [busy, setBusy] = useState(false),
    [detail, setDetail] = useState<InvoiceView>()
  const d = overview.data
  async function submit() {
    setBusy(true)
    try {
      await financeApi.apply({ orderId: +orderId, invoiceTitle: title, titleType, taxNo, email })
      toast('模拟发票申请已提交')
      setApply(false)
      overview.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  return (
    <div className="finance-space">
      <header className="finance-heading">
        <div>
          <HeadingWithHelp
            as="h1"
            label="模拟账单说明"
            help="全部费用均为实训模拟交易，电子凭证仅用于教学演示，不具备真实税务效力。"
          >
            我的账单与发票
          </HeadingWithHelp>
        </div>
        <button
          className="button primary"
          disabled={!d?.eligibleOrders.length}
          onClick={() => {
            setOrderId(String(d?.eligibleOrders[0]?.id || ''))
            setApply(true)
          }}
        >
          <Plus size={17} /> 申请发票
        </button>
      </header>
      <LoadState {...overview} retry={overview.refresh}>
        <div className="finance-balance">
          <div className="finance-balance-primary">
            <IconTile size="large">
              <Wallet size={22} />
            </IconTile>
            <span>实际培训费用</span>
            <strong>{money(d?.summary.netRevenue || 0)}</strong>
            <small>模拟账单累计金额</small>
          </div>
          <div className="finance-balance-secondary">
            <div>
              <IconTile tone="green" size="medium">
                <ArrowUpRight size={20} />
              </IconTile>
              <span>累计缴费</span>
              <strong>{money(d?.summary.totalPayment || 0)}</strong>
            </div>
            <div>
              <IconTile tone="amber" size="medium">
                <ArrowDownLeft size={20} />
              </IconTile>
              <span>累计退款</span>
              <strong>{money(d?.summary.totalRefund || 0)}</strong>
            </div>
          </div>
        </div>

        <div className="service-tabs finance-tabs">
          <button
            className={'service-tab ' + (tab === 'transactions' ? 'selected' : '')}
            onClick={() => setTab('transactions')}
          >
            <Wallet size={17} /> 交易流水
          </button>
          <button
            className={'service-tab ' + (tab === 'invoices' ? 'selected' : '')}
            onClick={() => setTab('invoices')}
          >
            <FileText size={17} /> 发票记录
          </button>
        </div>
        {tab === 'transactions' ? (
          <>
            <div className="filter-panel inline-filter">
              <select
                value={type}
                onChange={(e) => {
                  setType(e.target.value)
                  setPage(1)
                }}
              >
                <option value="">全部流水</option>
                <option value="PAYMENT">模拟缴费</option>
                <option value="REFUND">模拟退款</option>
              </select>
            </div>
            <LoadState {...transactions} retry={transactions.refresh}>
              <AdminTable
                headers={['交易流水号', '对应课程／订单', '交易类型', '金额', '交易时间']}
                count={transactions.data?.items.length || 0}
              >
                {transactions.data?.items.map(({ transaction: t, courseTitle }) => (
                  <tr key={t.id}>
                    <td>{t.transactionNo}</td>
                    <td>
                      <strong>{courseTitle}</strong>
                      <small>{t.orderNo}</small>
                    </td>
                    <td>
                      <span className={'badge ' + (t.type === 'PAYMENT' ? 'paid' : 'refunded')}>
                        {t.type === 'PAYMENT' ? '模拟缴费' : '模拟退款'}
                      </span>
                    </td>
                    <td className={t.type === 'PAYMENT' ? 'accent' : 'text-success'}>
                      {money(t.amount)}
                    </td>
                    <td>{dateTime(t.createdAt)}</td>
                  </tr>
                ))}
              </AdminTable>
              {transactions.data && <Pagination {...transactions.data} onChange={setPage} />}
            </LoadState>
          </>
        ) : (
          <AdminTable
            headers={['课程／订单', '发票抬头', '金额', '发票状态', '申请时间', '操作']}
            count={d?.invoices.length || 0}
          >
            {d?.invoices.map((v) => (
              <tr key={v.invoice.id}>
                <td>
                  <strong>{v.courseTitle}</strong>
                  <small>{v.orderNo}</small>
                </td>
                <td>
                  {v.invoice.invoiceTitle}
                  <small>{v.invoice.email}</small>
                </td>
                <td>{money(v.invoice.amount)}</td>
                <td>
                  <InvoiceBadge status={v.invoice.status} />
                </td>
                <td>{dateTime(v.invoice.appliedAt)}</td>
                <td>
                  <button className="button secondary" onClick={() => setDetail(v)}>
                    <Eye size={15} /> 详情
                  </button>
                </td>
              </tr>
            ))}
          </AdminTable>
        )}
      </LoadState>
      {apply && (
        <Modal
          title="申请模拟电子发票"
          help="发票金额以实际模拟缴费金额为准，申请需教务审核。"
          onClose={() => setApply(false)}
          footer={
            <>
              <button className="button secondary" onClick={() => setApply(false)}>
                取消
              </button>
              <button
                className="button primary"
                disabled={
                  busy ||
                  !orderId ||
                  !title.trim() ||
                  !email.trim() ||
                  (titleType === 'COMPANY' && !taxNo.trim())
                }
                onClick={submit}
              >
                提交申请
              </button>
            </>
          }
        >
          <label className="field-label">
            已缴费订单
            <select value={orderId} onChange={(e) => setOrderId(e.target.value)}>
              {d?.eligibleOrders.map((o) => (
                <option key={o.id} value={o.id}>
                  {o.courseTitle} · {money(o.amount)}
                </option>
              ))}
            </select>
          </label>
          <label className="field-label">
            抬头类型
            <select value={titleType} onChange={(e) => setTitleType(e.target.value)}>
              <option value="PERSONAL">个人</option>
              <option value="COMPANY">企业</option>
            </select>
          </label>
          <label className="field-label">
            发票抬头
            <input value={title} onChange={(e) => setTitle(e.target.value)} />
          </label>
          {titleType === 'COMPANY' && (
            <label className="field-label">
              企业税号
              <input value={taxNo} onChange={(e) => setTaxNo(e.target.value)} />
            </label>
          )}
          <label className="field-label">
            接收邮箱
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
          </label>
        </Modal>
      )}
      {detail && (
        <Modal
          title="模拟发票详情"
          onClose={() => setDetail(undefined)}
          footer={
            <button className="button primary" onClick={() => setDetail(undefined)}>
              关闭
            </button>
          }
        >
          <InvoiceDetail record={detail} />
        </Modal>
      )}
    </div>
  )
}
