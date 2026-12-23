export type OrderChange = {
  id: number
  orderId: number
  studentId: number
  studentName: string
  courseTitle: string
  orderNo: string
  amount: number
  sourceClassName: string
  targetClassName?: string
  changeType: 'TRANSFER' | 'REFUND'
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'WITHDRAWN'
  reason: string
  reviewNote?: string
  createdAt: string
  reviewedAt?: string
}

export const changeLabels = { TRANSFER: '转班', REFUND: '退费' }
export const changeStates = {
  PENDING: '待审批',
  APPROVED: '已通过',
  REJECTED: '已驳回',
  WITHDRAWN: '已撤回',
}
