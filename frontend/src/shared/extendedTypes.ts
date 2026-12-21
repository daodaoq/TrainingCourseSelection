import type { Course, Learning, Reply } from './types'
export interface WaitlistEntry {
  id: number
  classId: number
  courseId: number
  courseTitle: string
  className: string
  studentName: string
  status: 'WAITING' | 'OFFERED' | 'FULFILLED' | 'CANCELLED' | 'EXPIRED'
  position: number
  remaining: number
  offeredAt?: string
  expiresAt?: string
  orderId?: number
  createdAt: string
}
export interface Notice {
  id: number
  studentId: number
  type: string
  title: string
  content: string
  link: string
  readAt?: string
  createdAt: string
}
export interface Favorite {
  id: number
  course: Course
  createdAt: string
}
export interface TicketMessage {
  id: number
  senderName: string
  senderRole: 'STUDENT' | 'ADMIN'
  content: string
  createdAt: string
}
export interface Ticket {
  id: number
  studentId: number
  studentName: string
  title: string
  category: string
  priority: 'NORMAL' | 'HIGH' | 'URGENT'
  status: 'OPEN' | 'IN_PROGRESS' | 'RESOLVED'
  orderId?: number
  assignee?: string
  createdAt: string
  updatedAt: string
  messages: TicketMessage[]
}
export interface Lesson {
  id: number
  classId: number
  title: string
  objective: string
  content: string
  startAt: string
  endAt: string
  sortOrder: number
}
export interface LessonView {
  lesson: Lesson
  completed: boolean
  canCheckIn: boolean
  completedAt?: string
}
export interface Assignment {
  id: number
  classId: number
  title: string
  instructions: string
  deadline: string
  maxScore: number
  createdAt: string
}
export interface Submission {
  id: number
  assignmentId: number
  studentId: number
  content: string
  status: 'SUBMITTED' | 'GRADED'
  score?: number
  feedback?: string
  submittedAt: string
  gradedAt?: string
}
export interface AssignmentView {
  assignment: Assignment
  submission?: Submission
  canSubmit: boolean
}
export interface Certificate {
  id: number
  recordId: number
  studentId: number
  courseId: number
  code: string
  studentName: string
  courseTitle: string
  hours: number
  issuedAt: string
}
export interface CertificateEligibility {
  eligible: boolean
  reason: string
  certificate?: Certificate
}
export interface TeachingTrack {
  record: Learning
  lessons: LessonView[]
  assignments: AssignmentView[]
  certificate: CertificateEligibility
}
export interface AdminPlan {
  classId: number
  className: string
  lessons: Lesson[]
  assignments: Assignment[]
  submissions: { submission: Submission; studentName: string }[]
  totalCompletions: number
}
export interface Conversation {
  id: number
  title: string
  createdAt: string
  updatedAt: string
}
export interface ConversationDetail {
  conversation: Conversation
  messages: {
    id: number
    role: 'user' | 'assistant'
    content: string
    reply?: Reply
    createdAt: string
  }[]
}
export interface ChatReply extends Reply {
  conversationId: number
}
export interface AiMetrics {
  requests: number
  deepseek: number
  local: number
  toolCalls: number
  successfulTools: number
  averageMs: number
  sources: number
  tools: { name: string; calls: number; success: number; averageMs: number }[]
  retrieval: {
    requests: number
    success: number
    totalHits: number
    averageMs: number
    embeddingMode: string
  }
}
