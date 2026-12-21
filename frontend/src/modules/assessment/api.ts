import { api, post, put, query } from '../../shared/api'
import type { AdminExamResult, AttemptView, PaperView, Question, StudentExam } from './types'

export const assessmentApi = {
  exams: () => api<StudentExam[]>('/assessment/exams'),
  start: (paperId: number) => post<AttemptView>('/assessment/exams/' + paperId + '/start'),
  attempt: (id: number) => api<AttemptView>('/assessment/attempts/' + id),
  submit: (id: number, answers: { itemId: number; selected: string[] }[]) =>
    post<AttemptView>('/assessment/attempts/' + id + '/submit', { answers }),
  questions: (courseId?: number) =>
    api<Question[]>('/admin/assessment/questions' + query({ courseId })),
  saveQuestion: (id: number | undefined, form: Omit<Question, 'id'>) =>
    id
      ? put<Question>('/admin/assessment/questions/' + id, form)
      : post<Question>('/admin/assessment/questions', form),
  deleteQuestion: (id: number) => api('/admin/assessment/questions/' + id, { method: 'DELETE' }),
  papers: (classId?: number) => api<PaperView[]>('/admin/assessment/papers' + query({ classId })),
  savePaper: (id: number | undefined, form: unknown) =>
    id
      ? put<PaperView>('/admin/assessment/papers/' + id, form)
      : post<PaperView>('/admin/assessment/papers', form),
  publish: (id: number) => post<PaperView>('/admin/assessment/papers/' + id + '/publish'),
  close: (id: number) => post<PaperView>('/admin/assessment/papers/' + id + '/close'),
  deletePaper: (id: number) => api('/admin/assessment/papers/' + id, { method: 'DELETE' }),
  results: (id: number) => api<AdminExamResult[]>('/admin/assessment/papers/' + id + '/results'),
}
