export interface PriceQuote {
  originalAmount: number
  discountAmount: number
  payableAmount: number
  couponId?: number
  description: string
}
export interface Campaign {
  id: number
  title: string
  description: string
  discountType: 'FIXED' | 'PERCENT'
  discountValue: number
  minSpend: number
  courseId?: number
  totalStock: number
  claimedCount: number
  status: 'DRAFT' | 'ACTIVE' | 'PAUSED'
  startAt: string
  endAt: string
}
export interface CampaignView {
  campaign: Campaign
  courseTitle: string
  remaining: number
  claimable: boolean
  alreadyClaimed: boolean
}
export interface Coupon {
  id: number
  campaignId: number
  title: string
  discountType: 'FIXED' | 'PERCENT'
  discountValue: number
  minSpend: number
  courseId?: number
  courseTitle: string
  status: 'AVAILABLE' | 'RESERVED' | 'USED' | 'EXPIRED'
  orderId?: number
  claimedAt: string
  expiresAt: string
}
