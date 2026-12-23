export type Stage = {
  id: number
  courseId: number
  courseTitle: string
  courseLevel: string
  classId?: number
  className?: string
  startDate?: string
  remainingHours: number
  estimatedWeeks: number
  sequenceNo: number
  objective: string
  syllabus: string
  completed: boolean
}
export type PlanItem = {
  stage: Stage
  actualProgress?: number
  enrollmentStatus: string
  courseAvailable: boolean
}
export type StudyPlan = {
  plan: {
    id: number
    goal: string
    level: string
    weeklyHours: number
    rationale: string
    mode: string
    createdAt: string
  }
  items: PlanItem[]
  totalWeeks: number
}
