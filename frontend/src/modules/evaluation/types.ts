import type { PageResult } from '../../shared/Pagination'

export type ReviewStatus = 'PENDING' | 'PUBLISHED' | 'REJECTED' | 'HIDDEN'
export const reviewStatusLabels: Record<ReviewStatus, string> = {
  PENDING: '待审核',
  PUBLISHED: '已公开',
  REJECTED: '已驳回',
  HIDDEN: '已隐藏',
}
export interface RatingSummary {
  count: number
  overall: number
  content: number
  instructor: number
  service: number
  distribution: Record<number, number>
}
export interface ReviewFormData {
  recordId: number
  overall: number
  contentRating: number
  instructorRating: number
  serviceRating: number
  comment: string
  anonymous: boolean
}
export interface OwnReview extends ReviewFormData {
  id: number
  courseId: number
  classId: number
  courseTitle: string
  className: string
  status: ReviewStatus
  moderationNote?: string
  instructorReply?: string
  updatedAt: string
}
export interface PublicReview {
  id: number
  author: string
  overall: number
  contentRating: number
  instructorRating: number
  serviceRating: number
  comment: string
  instructorReply?: string
  replyInstructorName?: string
  repliedAt?: string
  updatedAt: string
}
export interface ReviewEligibility {
  eligible: boolean
  reason: string
  recordId?: number
  existing?: OwnReview
}
export interface ClassReviewOverview {
  summary: RatingSummary
  reviews: PageResult<PublicReview>
}
export interface CourseReviewOverview extends ClassReviewOverview {
  eligibility: ReviewEligibility
}
export interface AdminReview {
  review: OwnReview
  studentName: string
  studentId: number
}
