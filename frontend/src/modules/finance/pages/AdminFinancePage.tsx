import {
  ArrowDownLeft,
  ArrowUpRight,
  CheckCircle2,
  Download,
  Eye,
  FileText,
  Wallet,
} from 'lucide-react'
import { useState } from 'react'
import { AdminTable } from '../../../shared/AdminTable'
import { dateTime, message, money, query } from '../../../shared/api'
import { Pagination } from '../../../shared/Pagination'
import { LoadState, Modal, PageHeader, useToast } from '../../../shared/ui'
import { useRequest } from '../../../shared/useRequest'
import { financeApi } from '../api'
import { InvoiceBadge, InvoiceDetail } from '../components/InvoiceDetail'
import type { InvoiceView } from '../types'

export function AdminFinancePage() {
  const summary = useRequest(financeApi.adminSummary),
    daily = useRequest(financeApi.daily),
    toast = useToast()
  const [tab, setTab] = useState('transactions'),
    [page, setPage] = useState(1),
    [type, setType] = useState(''),
    [keyword, setKeyword] = useState(''),
    [from, setFrom] = useState(''),
    [to, setTo] = useState('')
  const transaction = useRequest(
    () => financeApi.adminTransactions(page, type, keyword, from, to),
    [page, type, keyword, from, to],
  )
  const [status, setStatus] = useState(''),
    invoices = useRequest(() => financeApi.adminInvoices(status), [status])
  const [detail, setDetail] = useState<InvoiceView>(),
    [decision, setDecision] = useState('ISSUE'),
    [note, setNote] = useState(''),
    [busy, setBusy] = useState(false)
  async function review() {
    if (!detail) return
    setBusy(true)
    try {
      const updated = await financeApi.review(detail.invoice.id, decision, note)
      setDetail(updated)
      toast('审核完成')
      invoices.refresh()
      summary.refresh()
    } catch (e) {
      toast(message(e), 'error')
    } finally {
      setBusy(false)
    }
  }
  const s = summary.data,
    days = daily.data || [],
    max = Math.max(1, ...days.map((x) => Math.max(x.payment, x.refund)))
  return (
    <>
      <PageHeader
        title="财务与模拟发票"
        description="查询缴退费流水、统计净收入、审核电子模拟发票并导出 CSV。"
      />
      <LoadState {...summary} retry={summary.refresh}>
        <div className="stats-grid">
          <div className="stat-card">
            <span className="stat-icon blue">
              <ArrowUpRight size={22} />
            </span>
            <div>
              <span>累计缴费</span>
              <strong className="small-stat">{money(s?.totalPayment || 0)}</strong>
            </div>
          </div>
          <div className="stat-card">
            <span className="stat-icon orange">
              <ArrowDownLeft size={22} />
            </span>
            <div>
              <span>累计退费</span>
              <strong className="small-stat">{money(s?.totalRefund || 0)}</strong>
            </div>
          </div>
          <div className="stat-card">
            <span className="stat-icon green">
              <Wallet size={22} />
            </span>
            <div>
              <span>模拟净收入</span>
              <strong className="small-stat">{money(s?.netRevenue || 0)}</strong>
            </div>
          </div>
          <div className="stat-card">
            <span className="stat-icon purple">
              <FileText size={22} />
            </span>
            <div>
              <span>待审核发票</span>
              <strong>{s?.pendingInvoices || 0}</strong>
            </div>
          </div>
        </div>
      </LoadState>
      <section className="panel finance-chart">
        <div className="panel-heading">
          <div>
            <h2>近 14 日缴退费趋势</h2>
            <p>模拟交易金额（元）</p>
          </div>
          <div className="chart-legend">
            <span>
              <i />
              缴费
            </span>
            <span>
              <i />
              退费
            </span>
          </div>
        </div>
        <LoadState {...daily} retry={daily.refresh}>
          <div className="chart-columns">
            {days.map((d) => (
              <div className="chart-day" key={d.date}>
                <div className="chart-pair">
                  <span
                    style={{ height: Math.max(2, (d.payment / max) * 100) + '%' }}
                    title={'缴费 ' + money(d.payment)}
                  />
                  <span
                    style={{ height: Math.max(2, (d.refund / max) * 100) + '%' }}
                    title={'退费 ' + money(d.refund)}
                  />
                </div>
                <small>{d.date.slice(5)}</small>
              </div>
            ))}
          </div>
        </LoadState>
      </section>
      <div className="service-tabs finance-tabs">
        <button
          className={'service-tab ' + (tab === 'transactions' ? 'selected' : '')}
          onClick={() => setTab('transactions')}
        >
          资金流水
        </button>
        <button
          className={'service-tab ' + (tab === 'invoices' ? 'selected' : '')}
          onClick={() => setTab('invoices')}
        >
          发票审核
        </button>
      </div>
      {tab === 'transactions' ? (
        <>
          <div className="filter-panel inline-filter">
            <div className="search-input">
              <input
                placeholder="订单号 / 流水号"
                value={keyword}
                onChange={(e) => {
                  setKeyword(e.target.value)
                  setPage(1)
                }}
              />
            </div>
            <select
              value={type}
              onChange={(e) => {
                setType(e.target.value)
                setPage(1)
              }}
            >
              <option value="">全部类型</option>
              <option value="PAYMENT">缴费</option>
              <option value="REFUND">退费</option>
            </select>
            <input
              type="date"
              value={from}
              onChange={(e) => {
                setFrom(e.target.value)
                setPage(1)
              }}
            />
            <input
              type="date"
              value={to}
              onChange={(e) => {
                setTo(e.target.value)
                setPage(1)
              }}
            />
            <a
              className="button secondary"
              href={'/api/admin/finance/transactions/export' + query({ type, from, to })}
            >
              <Download size={17} /> 导出 CSV
            </a>
          </div>
          <LoadState {...transaction} retry={transaction.refresh}>
            <AdminTable
              headers={['流水号', '学员', '课程／订单', '交易类型', '金额', '时间']}
              count={transaction.data?.items.length || 0}
            >
              {transaction.data?.items.map((v) => (
                <tr key={v.transaction.id}>
                  <td>{v.transaction.transactionNo}</td>
                  <td>{v.studentName}</td>
                  <td>
                    <strong>{v.courseTitle}</strong>
                    <small>{v.transaction.orderNo}</small>
                  </td>
                  <td>
                    <span
                      className={
                        'badge ' + (v.transaction.type === 'PAYMENT' ? 'paid' : 'refunded')
                      }
                    >
                      {v.transaction.type === 'PAYMENT' ? '缴费' : '退费'}
                    </span>
                  </td>
                  <td>{money(v.transaction.amount)}</td>
                  <td>{dateTime(v.transaction.createdAt)}</td>
                </tr>
              ))}
            </AdminTable>
            {transaction.data && <Pagination {...transaction.data} onChange={setPage} />}
          </LoadState>
        </>
      ) : (
        <>
          <div className="filter-panel inline-filter">
            <select value={status} onChange={(e) => setStatus(e.target.value)}>
              <option value="">全部发票</option>
              <option value="PENDING">待开票</option>
              <option value="ISSUED">已开具</option>
              <option value="REJECTED">已驳回</option>
              <option value="VOID">已作废</option>
            </select>
          </div>
          <LoadState {...invoices} retry={invoices.refresh}>
            <AdminTable
              headers={['学员', '课程／订单', '发票抬头', '金额', '状态', '申请时间', '操作']}
              count={invoices.data?.length || 0}
            >
              {invoices.data?.map((v) => (
                <tr key={v.invoice.id}>
                  <td>{v.studentName}</td>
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
                    <button
                      className="button secondary"
                      onClick={() => {
                        setDetail(v)
                        setDecision('ISSUE')
                        setNote('')
                      }}
                    >
                      <Eye size={15} />
                      {v.invoice.status === 'PENDING' ? '审核' : '查看'}
                    </button>
                  </td>
                </tr>
              ))}
            </AdminTable>
          </LoadState>
        </>
      )}
      {detail && (
        <Modal
          title="模拟发票审核"
          onClose={() => setDetail(undefined)}
          footer={
            <>
              <button className="button secondary" onClick={() => setDetail(undefined)}>
                关闭
              </button>
              {detail.invoice.status === 'PENDING' && (
                <button
                  className="button primary"
                  disabled={busy || (decision === 'REJECT' && !note.trim())}
                  onClick={review}
                >
                  <CheckCircle2 size={17} /> 提交审核
                </button>
              )}
            </>
          }
        >
          <InvoiceDetail record={detail} />
          {detail.invoice.status === 'PENDING' && (
            <>
              <label className="field-label">
                审核结果
                <select value={decision} onChange={(e) => setDecision(e.target.value)}>
                  <option value="ISSUE">通过并开具</option>
                  <option value="REJECT">驳回申请</option>
                </select>
              </label>
              <label className="field-label">
                审核备注
                <textarea rows={4} value={note} onChange={(e) => setNote(e.target.value)} />
              </label>
            </>
          )}
        </Modal>
      )}
    </>
  )
}
