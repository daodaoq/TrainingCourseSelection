import { api, post, query } from '../../shared/api'
import type { PageResult } from '../../shared/Pagination'
import type {
  DailyFinance,
  FinanceOverview,
  FinanceSummary,
  InvoiceView,
  TransactionView,
} from './types'
export const financeApi = {
  overview: () => api<FinanceOverview>('/finance/overview'),
  transactions: (page: number, type?: string) =>
    api<PageResult<TransactionView>>('/finance/transactions' + query({ page, type })),
  apply: (body: unknown) => post<InvoiceView>('/finance/invoices', body),
  adminSummary: () => api<FinanceSummary>('/admin/finance/summary'),
  daily: () => api<DailyFinance[]>('/admin/finance/daily'),
  adminTransactions: (page: number, type: string, keyword: string, from: string, to: string) =>
    api<PageResult<TransactionView>>(
      '/admin/finance/transactions' + query({ page, type, keyword, from, to }),
    ),
  adminInvoices: (status?: string) =>
    api<InvoiceView[]>('/admin/finance/invoices' + query({ status })),
  review: (id: number, decision: string, note: string) =>
    post<InvoiceView>('/admin/finance/invoices/' + id + '/review', { decision, note }),
}
