import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { AuthProvider, useAuth } from './modules/auth/context/AuthContext'
import { Login } from './modules/auth/pages/Login'
import { Layout } from './shared/Layout'
import { Logo, ToastProvider } from './shared/ui'

const StudentChangesPage = lazy(() =>
  import('./modules/enrollment/changes/StudentChangesPage').then((m) => ({
    default: m.StudentChangesPage,
  })),
)
const AdminChangesPage = lazy(() =>
  import('./modules/enrollment/changes/AdminChangesPage').then((m) => ({
    default: m.AdminChangesPage,
  })),
)
const StudyPlanPage = lazy(() =>
  import('./modules/planning/pages/StudyPlanPage').then((m) => ({ default: m.StudyPlanPage })),
)
const LearningWarningsPage = lazy(() =>
  import('./modules/warning/pages/LearningWarningsPage').then((m) => ({
    default: m.LearningWarningsPage,
  })),
)
const OperationsAnalyticsPage = lazy(() =>
  import('./modules/analytics/pages/OperationsAnalyticsPage').then((m) => ({
    default: m.OperationsAnalyticsPage,
  })),
)

const DashboardPage = lazy(() =>
  import('./modules/dashboard/pages/DashboardPage').then((m) => ({ default: m.DashboardPage })),
)
const CoursesPage = lazy(() =>
  import('./modules/catalog/pages/CoursesPage').then((m) => ({ default: m.CoursesPage })),
)
const CourseDetailPage = lazy(() =>
  import('./modules/catalog/pages/CourseDetailPage').then((m) => ({ default: m.CourseDetailPage })),
)
const ClassesPage = lazy(() =>
  import('./modules/catalog/pages/ClassesPage').then((m) => ({ default: m.ClassesPage })),
)
const OrdersPage = lazy(() =>
  import('./modules/enrollment/pages/OrdersPage').then((m) => ({ default: m.OrdersPage })),
)
const LearningPage = lazy(() =>
  import('./modules/learning/pages/LearningPage').then((m) => ({ default: m.LearningPage })),
)
const WaitlistPage = lazy(() =>
  import('./modules/waitlist/pages/WaitlistPage').then((m) => ({ default: m.WaitlistPage })),
)
const TeachingPage = lazy(() =>
  import('./modules/teaching/pages/TeachingPage').then((m) => ({ default: m.TeachingPage })),
)
const SupportPage = lazy(() =>
  import('./modules/support/pages/SupportPage').then((m) => ({ default: m.SupportPage })),
)
const CourseResourcePage = lazy(() =>
  import('./modules/resource/pages/CourseResourcePage').then((m) => ({
    default: m.CourseResourcePage,
  })),
)
const AssistantPage = lazy(() =>
  import('./modules/assistant/pages/AssistantPage').then((m) => ({ default: m.AssistantPage })),
)
const KnowledgePage = lazy(() =>
  import('./modules/knowledge/pages/KnowledgePage').then((m) => ({ default: m.KnowledgePage })),
)
const AssessmentPage = lazy(() =>
  import('./modules/assessment/pages/AssessmentPage').then((m) => ({ default: m.AssessmentPage })),
)
const ExamTakingPage = lazy(() =>
  import('./modules/assessment/pages/ExamTakingPage').then((m) => ({ default: m.ExamTakingPage })),
)
const CouponPage = lazy(() =>
  import('./modules/marketing/pages/CouponPage').then((m) => ({ default: m.CouponPage })),
)
const FinancePage = lazy(() =>
  import('./modules/finance/pages/FinancePage').then((m) => ({ default: m.FinancePage })),
)
const RegisterPage = lazy(() =>
  import('./modules/auth/pages/RegisterPage').then((m) => ({ default: m.RegisterPage })),
)
const AccountPage = lazy(() =>
  import('./modules/auth/pages/AccountPage').then((m) => ({ default: m.AccountPage })),
)
const FileLibraryPage = lazy(() =>
  import('./modules/storage/pages/FileLibraryPage').then((m) => ({ default: m.FileLibraryPage })),
)
const OrderActivityPage = lazy(() =>
  import('./modules/search/pages/OrderActivityPage').then((m) => ({
    default: m.OrderActivityPage,
  })),
)
const MiddlewarePage = lazy(() =>
  import('./modules/admin/pages/MiddlewarePage').then((m) => ({ default: m.MiddlewarePage })),
)
const AdminLayout = lazy(() =>
  import('./modules/admin/layout/AdminLayout').then((m) => ({ default: m.AdminLayout })),
)
const AdminDashboard = lazy(() =>
  import('./modules/admin/pages/AdminDashboard').then((m) => ({ default: m.AdminDashboard })),
)
const AdminCourses = lazy(() =>
  import('./modules/admin/pages/AdminCourses').then((m) => ({ default: m.AdminCourses })),
)
const AdminClasses = lazy(() =>
  import('./modules/admin/pages/AdminClasses').then((m) => ({ default: m.AdminClasses })),
)
const AdminOrders = lazy(() =>
  import('./modules/admin/pages/AdminOrders').then((m) => ({ default: m.AdminOrders })),
)
const AdminLearning = lazy(() =>
  import('./modules/admin/pages/AdminLearning').then((m) => ({ default: m.AdminLearning })),
)
const AdminKnowledge = lazy(() =>
  import('./modules/admin/pages/AdminKnowledge').then((m) => ({ default: m.AdminKnowledge })),
)
const AdminWaitlist = lazy(() =>
  import('./modules/admin/pages/AdminWaitlist').then((m) => ({ default: m.AdminWaitlist })),
)
const AdminTeaching = lazy(() =>
  import('./modules/admin/pages/AdminTeaching').then((m) => ({ default: m.AdminTeaching })),
)
const AdminTickets = lazy(() =>
  import('./modules/admin/pages/AdminTickets').then((m) => ({ default: m.AdminTickets })),
)
const AdminAI = lazy(() =>
  import('./modules/admin/pages/AdminAI').then((m) => ({ default: m.AdminAI })),
)
const AdminQuestionPage = lazy(() =>
  import('./modules/assessment/pages/AdminQuestionPage').then((m) => ({
    default: m.AdminQuestionPage,
  })),
)
const AdminPaperPage = lazy(() =>
  import('./modules/assessment/pages/AdminPaperPage').then((m) => ({ default: m.AdminPaperPage })),
)
const AdminCampaignPage = lazy(() =>
  import('./modules/marketing/pages/AdminCampaignPage').then((m) => ({
    default: m.AdminCampaignPage,
  })),
)
const AdminFinancePage = lazy(() =>
  import('./modules/finance/pages/AdminFinancePage').then((m) => ({ default: m.AdminFinancePage })),
)
const AdminPersonalPage = lazy(() =>
  import('./modules/admin/pages/AdminPersonalPage').then((m) => ({ default: m.AdminPersonalPage })),
)
const AdminAccountPage = lazy(() =>
  import('./modules/admin/pages/AdminAccountPage').then((m) => ({ default: m.AdminAccountPage })),
)
const AdminAuditPage = lazy(() =>
  import('./modules/admin/pages/AdminAuditPage').then((m) => ({ default: m.AdminAuditPage })),
)

const TeacherLayout = lazy(() =>
  import('./modules/instructor/layout/TeacherLayout').then((m) => ({ default: m.TeacherLayout })),
)
const TeacherDashboard = lazy(() =>
  import('./modules/instructor/pages/TeacherDashboard').then((m) => ({
    default: m.TeacherDashboard,
  })),
)
const TeacherClassPage = lazy(() =>
  import('./modules/instructor/pages/TeacherClassPage').then((m) => ({
    default: m.TeacherClassPage,
  })),
)
const TeacherAccountPage = lazy(() =>
  import('./modules/instructor/pages/TeacherAccountPage').then((m) => ({
    default: m.TeacherAccountPage,
  })),
)
const AdminInstructorPage = lazy(() =>
  import('./modules/instructor/pages/AdminInstructorPage').then((m) => ({
    default: m.AdminInstructorPage,
  })),
)

const MyReviewsPage = lazy(() =>
  import('./modules/evaluation/pages/MyReviewsPage').then((m) => ({ default: m.MyReviewsPage })),
)
const AdminEvaluationPage = lazy(() =>
  import('./modules/evaluation/pages/AdminEvaluationPage').then((m) => ({
    default: m.AdminEvaluationPage,
  })),
)

function LoadingScreen() {
  return (
    <div className="splash">
      <Logo />
      <p>正在加载学途无忧…</p>
    </div>
  )
}

function Screen() {
  const { user, loading } = useAuth()
  const location = useLocation()
  if (loading) return <LoadingScreen />
  if (!user)
    return location.pathname === '/register' ? (
      <RegisterPage />
    ) : (
      <Login
        key={
          location.pathname.startsWith('/admin')
            ? 'admin'
            : location.pathname.startsWith('/teacher')
              ? 'teacher'
              : 'student'
        }
        admin={location.pathname.startsWith('/admin')}
        teacher={location.pathname.startsWith('/teacher')}
      />
    )
  if (user.role === 'ADMIN')
    return (
      <Routes>
        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<AdminDashboard />} />
          <Route path="courses" element={<AdminCourses />} />
          <Route path="classes" element={<AdminClasses />} />
          <Route path="orders" element={<AdminOrders />} />
          <Route path="order-changes" element={<AdminChangesPage />} />
          <Route path="warnings" element={<LearningWarningsPage />} />
          <Route path="analytics" element={<OperationsAnalyticsPage />} />
          <Route path="learning" element={<AdminLearning />} />
          <Route path="waitlist" element={<AdminWaitlist />} />
          <Route path="teaching" element={<AdminTeaching />} />
          <Route path="questions" element={<AdminQuestionPage />} />
          <Route path="papers" element={<AdminPaperPage />} />
          <Route path="campaigns" element={<AdminCampaignPage />} />
          <Route path="finance" element={<AdminFinancePage />} />
          <Route path="tickets" element={<AdminTickets />} />
          <Route path="students" element={<AdminAccountPage />} />
          <Route path="account" element={<AdminPersonalPage />} />
          <Route path="instructors" element={<AdminInstructorPage />} />
          <Route path="evaluations" element={<AdminEvaluationPage />} />
          <Route path="knowledge" element={<AdminKnowledge />} />
          <Route path="assistant" element={<AssistantPage />} />
          <Route path="resources" element={<CourseResourcePage />} />
          <Route path="ai" element={<AdminAI />} />
          <Route path="audit" element={<AdminAuditPage />} />
          <Route path="files" element={<FileLibraryPage admin />} />
          <Route path="order-events" element={<OrderActivityPage admin />} />
          <Route path="middleware" element={<MiddlewarePage />} />
        </Route>
        <Route path="*" element={<Navigate to="/admin" replace />} />
      </Routes>
    )
  if (user.role === 'TEACHER')
    return (
      <Routes>
        <Route path="/teacher" element={<TeacherLayout />}>
          <Route index element={<TeacherDashboard />} />
          <Route path="classes/:id" element={<TeacherClassPage />} />
          <Route path="account" element={<TeacherAccountPage />} />
          <Route path="assistant" element={<AssistantPage />} />
          <Route path="resources" element={<CourseResourcePage />} />
          <Route path="warnings" element={<LearningWarningsPage />} />
        </Route>
        <Route path="*" element={<Navigate to="/teacher" replace />} />
      </Routes>
    )
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<DashboardPage />} />
        <Route path="courses" element={<CoursesPage />} />
        <Route path="courses/:id" element={<CourseDetailPage />} />
        <Route path="classes" element={<ClassesPage />} />
        <Route path="orders" element={<OrdersPage />} />
        <Route path="orders/changes" element={<StudentChangesPage />} />
        <Route path="study-plan" element={<StudyPlanPage />} />
        <Route path="warnings" element={<LearningWarningsPage />} />
        <Route path="files" element={<FileLibraryPage />} />
        <Route path="resources" element={<CourseResourcePage />} />
        <Route path="order-events" element={<OrderActivityPage />} />
        <Route path="learning" element={<LearningPage />} />
        <Route path="evaluations" element={<MyReviewsPage />} />
        <Route path="waitlist" element={<WaitlistPage />} />
        <Route path="teaching" element={<TeachingPage />} />
        <Route path="assessment" element={<AssessmentPage />} />
        <Route path="assessment/attempt/:id" element={<ExamTakingPage />} />
        <Route path="coupons" element={<CouponPage />} />
        <Route path="finance" element={<FinancePage />} />
        <Route path="support" element={<SupportPage />} />
        <Route path="assistant" element={<AssistantPage />} />
        <Route path="knowledge" element={<KnowledgePage />} />
        <Route path="account" element={<AccountPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  )
}

export function App() {
  return (
    <AuthProvider>
      <ToastProvider>
        <Suspense fallback={<LoadingScreen />}>
          <Screen />
        </Suspense>
      </ToastProvider>
    </AuthProvider>
  )
}
