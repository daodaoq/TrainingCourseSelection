export interface QuestionOption {
  key: string
  text: string
}
export interface Question {
  id: number
  courseId: number
  questionType: 'SINGLE' | 'MULTIPLE' | 'JUDGMENT'
  prompt: string
  options: QuestionOption[]
  correct: string[]
  explanation: string
  difficulty: 'EASY' | 'MEDIUM' | 'HARD'
}
export interface PaperItemRequest {
  questionId: number
  points: number
}
export interface ExamPaper {
  id: number
  classId: number
  title: string
  instructions: string
  durationMinutes: number
  passScore: number
  totalScore: number
  maxAttempts: number
  required: boolean
  status: 'DRAFT' | 'PUBLISHED' | 'CLOSED'
  startAt: string
  endAt: string
}
export interface PaperView {
  paper: ExamPaper
  className: string
  courseTitle: string
  items: PaperItemRequest[]
  attempts: number
  passedAttempts: number
}
export interface AttemptSummary {
  id: number
  paperId: number
  attemptNo: number
  status: 'IN_PROGRESS' | 'SUBMITTED' | 'EXPIRED'
  startedAt: string
  deadlineAt: string
  submittedAt?: string
  score?: number
  passed?: boolean
}
export interface StudentExam {
  paperId: number
  classId: number
  className: string
  courseTitle: string
  title: string
  instructions: string
  durationMinutes: number
  passScore: number
  totalScore: number
  maxAttempts: number
  required: boolean
  startAt: string
  endAt: string
  availability: 'OPEN' | 'UPCOMING' | 'CLOSED'
  canStart: boolean
  attempts: AttemptSummary[]
}
export interface ExamItem {
  id: number
  questionType: Question['questionType']
  prompt: string
  options: QuestionOption[]
  points: number
}
export interface AnswerResult {
  itemId: number
  prompt: string
  options: QuestionOption[]
  selected: string[]
  correctAnswers: string[]
  correct: boolean
  points: number
  awardedPoints: number
  explanation: string
}
export interface AttemptView {
  attempt: AttemptSummary
  title: string
  totalScore: number
  passScore: number
  items: ExamItem[]
  results: AnswerResult[]
}
export interface AdminExamResult {
  studentName: string
  attempt: AttemptSummary
}
