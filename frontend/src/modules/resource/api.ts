import { api, post, put, query } from '../../shared/api'
import type { PageResult } from '../../shared/Pagination'
import type { CourseResource, LessonOption, ResourceCategory, ResourceOptions } from './types'
import type { Profile } from '../../shared/types'

export function resourceEndpoint(role?: Profile['role']) {
  return (role === 'ADMIN' ? '/admin' : role === 'TEACHER' ? '/teacher' : '') + '/course-resources'
}
export function resourceApi(endpoint: string) {
  return {
    options: () => api<ResourceOptions>(endpoint + '/options'),
    lessons: (classId: number) =>
      api<LessonOption[]>(endpoint + '/classes/' + classId + '/lessons'),
    list: (filters: {
      courseId?: number
      classId?: number
      lessonId?: number
      keyword: string
      state: string
      page: number
    }) => api<PageResult<CourseResource>>(endpoint + query({ ...filters, size: 12 })),
    upload: async (body: FormData) => {
      const response = await fetch('/api' + endpoint, {
        method: 'POST',
        body,
        credentials: 'same-origin',
      })
      if (!response.ok) {
        const error = await response.json().catch(() => null)
        throw new Error(error?.message || '课程资源上传失败')
      }
      return (await response.json()) as CourseResource
    },
    update: (
      id: number,
      body: { title: string; description: string; category: ResourceCategory },
    ) => put<CourseResource>(endpoint + '/' + id, body),
    publish: (id: number) => post<CourseResource>(endpoint + '/' + id + '/publish'),
    withdraw: (id: number) => post<CourseResource>(endpoint + '/' + id + '/withdraw'),
    remove: (id: number) => api(endpoint + '/' + id, { method: 'DELETE' }),
  }
}
