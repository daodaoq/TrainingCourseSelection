import type { TrainingClass } from '../../shared/types'
import type { AdminPlan } from '../../shared/extendedTypes'
import type { PaperView } from '../assessment/types'

export interface InstructorProfile {
  id: number
  accountId: number
  username: string
  displayName: string
  specialty: string
  bio: string
  email: string
  phone: string
  status: 'ACTIVE' | 'INACTIVE'
  classes: TrainingClass[]
}

export type InstructorForm = Pick<
  InstructorProfile,
  'displayName' | 'specialty' | 'bio' | 'email' | 'phone'
>

export interface TeacherDashboardData {
  displayName: string
  specialty: string
  classCount: number
  studentCount: number
  pendingAssignments: number
  lessonCount: number
  classes: TrainingClass[]
}

export interface TeacherRosterEntry {
  studentId: number
  displayName: string
  email: string
  phone: string
  progress: number
  learningStatus: string
}

export interface TeacherClassDetail {
  trainingClass: TrainingClass
  plan: AdminPlan
  students: TeacherRosterEntry[]
  exams: PaperView[]
}
