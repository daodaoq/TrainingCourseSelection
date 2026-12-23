export type ResourceCategory = 'DOCUMENT' | 'VIDEO' | 'EXERCISE' | 'OTHER'
export type ResourceState = 'DRAFT' | 'PUBLISHED' | 'WITHDRAWN'
export interface CourseResource {
  id: number
  courseId: number
  courseTitle: string
  classId?: number
  className: string
  lessonId?: number
  lessonTitle: string
  title: string
  description: string
  category: ResourceCategory
  fileName: string
  mediaType: string
  sizeBytes: number
  state: ResourceState
  previewable: boolean
  manageable: boolean
  accessed: boolean
  readers: number
  createdAt: string
  publishedAt?: string
}
export interface ResourceOptions {
  courses: { id: number; title: string }[]
  classes: { id: number; courseId: number; name: string }[]
}
export interface LessonOption {
  id: number
  title: string
}
export const categoryLabels: Record<ResourceCategory, string> = {
  DOCUMENT: '课程课件',
  VIDEO: '教学视频',
  EXERCISE: '练习资料',
  OTHER: '其他资料',
}
export const stateLabels: Record<ResourceState, string> = {
  DRAFT: '草稿',
  PUBLISHED: '已发布',
  WITHDRAWN: '已撤回',
}
export function fileSize(bytes: number) {
  return bytes < 1024 * 1024
    ? Math.max(1, Math.round(bytes / 1024)) + ' KB'
    : (bytes / 1024 / 1024).toFixed(1) + ' MB'
}
