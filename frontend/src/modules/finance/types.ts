import type { PageResult } from '../../shared/Pagination'
import type { Order } from '../../shared/types'
export interface PaymentTransaction {
  id: number
  transactionNo: string
  studentId: number
  orderId: number
  orderNo: string
  type: 'PAYMENT' | 'REFUND'
  amount: number
  channel: string
  createdAt: string
}
export interface TransactionView {
  transaction: PaymentTransaction
  studentName: string
  courseTitle: string
}
export interface Invoice {
  id: number
  orderId: number
  studentId: number
  invoiceTitle: string
  taxNo?: string
  email: string
  titleType: 'PERSONAL' | 'COMPANY'
  amount: number
  status: 'PENDING' | 'ISSUED' | 'REJECTED' | 'VOID'
  invoiceNo?: string
  adminNote?: string
  appliedAt: string
  handledAt?: string
}
export interface InvoiceEvent {
  id: number
  type: string
  description: string
  createdAt: string
}
export interface InvoiceView {
  invoice: Invoice
  studentName: string
  orderNo: string
  courseTitle: string
  events: InvoiceEvent[]
}
export interface FinanceSummary {
  totalPayment: number
  totalRefund: number
  netRevenue: number
  paymentCount: number
  refundCount: number
  pendingInvoices: number
  issuedInvoices: number
}
export interface DailyFinance {
  date: string
  payment: number
  refund: number
  netRevenue: number
}
export interface FinanceOverview {
  summary: FinanceSummary
  transactions: PageResult<TransactionView>
  invoices: InvoiceView[]
  eligibleOrders: Order[]
}
