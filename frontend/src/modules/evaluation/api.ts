import { api, post, put, query } from '../../shared/api'
import type { PageResult } from '../../shared/Pagination'
import type {
  AdminReview,
  ClassReviewOverview,
  CourseReviewOverview,
  OwnReview,
  PublicReview,
  ReviewFormData,
} from './types'

export const evaluationApi = {
  course: (courseId: number, page = 1) =>
    api<CourseReviewOverview>('/evaluations/courses/' + courseId + query({ page })),
  mine: () => api<OwnReview[]>('/evaluations/mine'),
  submit: (courseId: number, form: ReviewFormData) =>
    put<OwnReview>('/evaluations/courses/' + courseId, form),
  adminList: (filters: { status?: string; keyword?: string; courseId?: number; page: number }) =>
    api<PageResult<AdminReview>>('/admin/evaluations' + query(filters)),
  moderate: (reviewId: number, decision: string, note: string) =>
    post<AdminReview>('/admin/evaluations/' + reviewId + '/moderate', { decision, note }),
  classOverview: (classId: number, page = 1) =>
    api<ClassReviewOverview>('/teacher/classes/' + classId + '/evaluations' + query({ page })),
  reply: (classId: number, reviewId: number, content: string) =>
    post<PublicReview>('/teacher/classes/' + classId + '/evaluations/' + reviewId + '/reply', {
      content,
    }),
}
