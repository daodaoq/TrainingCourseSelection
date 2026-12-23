export interface Profile {
  id: number
  username: string
  displayName: string
  phone: string
  email: string
  role: 'STUDENT' | 'ADMIN' | 'TEACHER'
  avatarUrl?: string | null
}
export interface Course {
  id: number
  title: string
  category: string
  level: string
  summary: string
  description: string
  audience: string
  syllabus: string
  hours: number
  price: number
  icon: string
  color: string
}
export interface TrainingClass {
  id: number
  courseId: number
  courseTitle: string
  category: string
  icon: string
  color: string
  price: number
  name: string
  instructor: string
  location: string
  format: string
  schedule: string
  startDate: string
  endDate: string
  capacity: number
  taken: number
  remaining: number
  status: 'OPEN' | 'FULL' | 'STARTED' | 'ENDED'
}
export interface OrderEvent {
  id: number
  eventType: string
  description: string
  createdAt: string
}
export interface Order {
  id: number
  orderNo: string
  classId: number
  courseId: number
  courseTitle: string
  icon: string
  color: string
  className: string
  instructor: string
  format: string
  schedule: string
  startDate: string
  endDate: string
  amount: number
  pricing?: import('../modules/marketing/types').PriceQuote
  status: 'PENDING' | 'PAID' | 'CANCELLED' | 'REFUNDED' | 'EXPIRED'
  createdAt: string
  paidAt?: string
  refundedAt?: string
  canPay: boolean
  canCancel: boolean
  canTransfer: boolean
  canRefund: boolean
  events: OrderEvent[]
}
export interface Learning {
  id: number
  orderId: number
  classId: number
  courseId: number
  courseTitle: string
  icon: string
  color: string
  className: string
  instructor: string
  startDate: string
  endDate: string
  progress: number
  status: 'ACTIVE' | 'COMPLETED' | 'CLOSED'
  updatedAt: string
}
export interface Dashboard {
  totalCourses: number
  openClasses: number
  pendingOrders: number
  activeLearning: number
  courses: Course[]
  upcoming: TrainingClass[]
  learning: Learning[]
}
export interface KnowledgeDoc {
  id: number
  title: string
  source: string
  body: string
  official: boolean
  chunks: number
  createdAt: string
}
export interface Hit {
  documentId: number
  title: string
  source: string
  chunk: number
  score: number
  text: string
}
export interface KnowledgeStatus {
  embedding: string
  collection: string
  ready: boolean
  documents: number
  chunks: number
}
export interface SearchResult {
  mode: string
  hits: Hit[]
  retrieval: {
    vectorAvailable: boolean
    keywordAvailable: boolean
    vectorCandidates: number
    keywordCandidates: number
    uniqueCandidates: number
    rerankMethod: string
  }
}
export interface ActionCard {
  token: string
  type: string
  label: string
  description: string
}
export interface Reply {
  answer: string
  mode: 'deepseek' | 'local'
  sources: Hit[]
  actions: ActionCard[]
  tools: string[]
}
export interface Turn {
  role: 'user' | 'assistant'
  content: string
}
