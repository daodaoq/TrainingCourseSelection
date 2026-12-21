import { api, post, put } from '../../shared/api'
import type { AdminExamResult } from '../assessment/types'
import type {
  InstructorForm,
  InstructorProfile,
  TeacherClassDetail,
  TeacherDashboardData,
} from './types'

export const teacherApi = {
  dashboard: () => api<TeacherDashboardData>('/teacher/dashboard'),
  detail: (id: number) => api<TeacherClassDetail>('/teacher/classes/' + id),
  results: (classId: number, paperId: number) =>
    api<AdminExamResult[]>('/teacher/classes/' + classId + '/exams/' + paperId + '/results'),
}

const base = '/admin/instructors'
export const instructorApi = {
  list: () => api<InstructorProfile[]>(base),
  create: (body: InstructorForm & { username: string; password: string }) =>
    post<InstructorProfile>(base, body),
  update: (id: number, body: InstructorForm) => put<InstructorProfile>(base + '/' + id, body),
  setActive: (id: number, active: boolean) =>
    post<InstructorProfile>(base + '/' + id + (active ? '/enable' : '/disable')),
  assign: (id: number, classId: number) =>
    post<InstructorProfile>(base + '/' + id + '/classes/' + classId),
  unassign: (classId: number) => api(base + '/classes/' + classId, { method: 'DELETE' }),
}
