import { lazy } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { GuestOnly } from './auth/GuestOnly'
import { RequireAuth } from './auth/RequireAuth'
import { RequireRole } from './auth/RequireRole'
import { AppLayout } from './layouts/AppLayout'
import { PublicLayout } from './layouts/PublicLayout'
import { ForbiddenPage } from './components/ForbiddenPage'
import { NotFoundPage } from './components/NotFoundPage'

const LoginPage = lazy(() => import('./pages/auth/LoginPage').then((m) => ({ default: m.LoginPage })))
const RegisterPage = lazy(() => import('./pages/auth/RegisterPage').then((m) => ({ default: m.RegisterPage })))
const ForgotPasswordPage = lazy(() => import('./pages/auth/ForgotPasswordPage').then((m) => ({ default: m.ForgotPasswordPage })))
const ResetPasswordPage = lazy(() => import('./pages/auth/ResetPasswordPage').then((m) => ({ default: m.ResetPasswordPage })))
const ProfilePage = lazy(() => import('./pages/auth/ProfilePage').then((m) => ({ default: m.ProfilePage })))
const HomePage = lazy(() => import('./pages/discover/HomePage').then((m) => ({ default: m.HomePage })))
const EventListPage = lazy(() => import('./pages/discover/EventListPage').then((m) => ({ default: m.EventListPage })))
const EventDetailPage = lazy(() => import('./pages/discover/EventDetailPage').then((m) => ({ default: m.EventDetailPage })))
const MyTicketsPage = lazy(() => import('./pages/tickets/MyTicketsPage').then((m) => ({ default: m.MyTicketsPage })))
const TicketDetailPage = lazy(() => import('./pages/tickets/TicketDetailPage').then((m) => ({ default: m.TicketDetailPage })))
const FeedbackPage = lazy(() => import('./pages/tickets/FeedbackPage').then((m) => ({ default: m.FeedbackPage })))
const CashierLookupPage = lazy(() => import('./pages/cashier/CashierLookupPage').then((m) => ({ default: m.CashierLookupPage })))
const ConfirmPaymentPage = lazy(() => import('./pages/cashier/ConfirmPaymentPage').then((m) => ({ default: m.ConfirmPaymentPage })))
const RefundListPage = lazy(() => import('./pages/cashier/RefundListPage').then((m) => ({ default: m.RefundListPage })))
const ConfirmRefundPage = lazy(() => import('./pages/cashier/ConfirmRefundPage').then((m) => ({ default: m.ConfirmRefundPage })))
const LedgerPage = lazy(() => import('./pages/cashier/LedgerPage').then((m) => ({ default: m.LedgerPage })))
const VoucherDetailPage = lazy(() => import('./pages/cashier/VoucherDetailPage').then((m) => ({ default: m.VoucherDetailPage })))
const CheckinSelectPage = lazy(() => import('./pages/checkin/CheckinSelectPage').then((m) => ({ default: m.CheckinSelectPage })))
const CheckinScanPage = lazy(() => import('./pages/checkin/CheckinScanPage').then((m) => ({ default: m.CheckinScanPage })))
const AdminDashboardPage = lazy(() => import('./pages/admin/AdminDashboardPage').then((m) => ({ default: m.AdminDashboardPage })))
const AdminEventListPage = lazy(() => import('./pages/admin/AdminEventListPage').then((m) => ({ default: m.AdminEventListPage })))
const AdminEventFormPage = lazy(() => import('./pages/admin/AdminEventFormPage').then((m) => ({ default: m.AdminEventFormPage })))
const AdminEventRegistrationsPage = lazy(() => import('./pages/admin/AdminEventRegistrationsPage').then((m) => ({ default: m.AdminEventRegistrationsPage })))
const AdminCategoriesPage = lazy(() => import('./pages/admin/AdminCategoriesPage').then((m) => ({ default: m.AdminCategoriesPage })))
const AdminUsersPage = lazy(() => import('./pages/admin/AdminUsersPage').then((m) => ({ default: m.AdminUsersPage })))

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<PublicLayout />}>
          <Route index element={<HomePage />} />
          <Route path="events" element={<EventListPage />} />
          <Route path="events/:id" element={<EventDetailPage />} />
          <Route
            path="login"
            element={
              <GuestOnly>
                <LoginPage />
              </GuestOnly>
            }
          />
          <Route
            path="register"
            element={
              <GuestOnly>
                <RegisterPage />
              </GuestOnly>
            }
          />
          <Route
            path="forgot-password"
            element={
              <GuestOnly>
                <ForgotPasswordPage />
              </GuestOnly>
            }
          />
          <Route
            path="reset-password/:token"
            element={
              <GuestOnly>
                <ResetPasswordPage />
              </GuestOnly>
            }
          />
          <Route path="403" element={<ForbiddenPage />} />
          <Route path="*" element={<NotFoundPage />} />
          <Route path="home" element={<Navigate to="/" replace />} />
        </Route>

        <Route
          element={
            <RequireAuth>
              <AppLayout />
            </RequireAuth>
          }
        >
          <Route path="profile" element={<ProfilePage />} />

          <Route
            path="my-tickets"
            element={
              <RequireRole roles={['ATTENDEE']}>
                <MyTicketsPage />
              </RequireRole>
            }
          />
          <Route
            path="my-tickets/:code"
            element={
              <RequireRole roles={['ATTENDEE']}>
                <TicketDetailPage />
              </RequireRole>
            }
          />
          <Route
            path="my-tickets/:code/feedback"
            element={
              <RequireRole roles={['ATTENDEE']}>
                <FeedbackPage />
              </RequireRole>
            }
          />

          <Route
            path="cashier"
            element={
              <RequireRole roles={['CASHIER']}>
                <CashierLookupPage />
              </RequireRole>
            }
          />
          <Route
            path="cashier/payments/:code"
            element={
              <RequireRole roles={['CASHIER']}>
                <ConfirmPaymentPage />
              </RequireRole>
            }
          />
          <Route
            path="cashier/refunds"
            element={
              <RequireRole roles={['CASHIER']}>
                <RefundListPage />
              </RequireRole>
            }
          />
          <Route
            path="cashier/refunds/:code"
            element={
              <RequireRole roles={['CASHIER']}>
                <ConfirmRefundPage />
              </RequireRole>
            }
          />

          <Route
            path="ledger"
            element={
              <RequireRole roles={['CASHIER', 'ADMIN']}>
                <LedgerPage />
              </RequireRole>
            }
          />
          <Route
            path="ledger/:voucherCode"
            element={
              <RequireRole roles={['CASHIER', 'ADMIN']}>
                <VoucherDetailPage />
              </RequireRole>
            }
          />

          <Route
            path="check-in"
            element={
              <RequireRole roles={['CHECKIN', 'ADMIN']}>
                <CheckinSelectPage />
              </RequireRole>
            }
          />
          <Route
            path="check-in/:eventId"
            element={
              <RequireRole roles={['CHECKIN', 'ADMIN']}>
                <CheckinScanPage />
              </RequireRole>
            }
          />

          <Route
            path="admin"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminDashboardPage />
              </RequireRole>
            }
          />
          <Route
            path="admin/events"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminEventListPage />
              </RequireRole>
            }
          />
          <Route
            path="admin/events/:id"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminEventFormPage />
              </RequireRole>
            }
          />
          <Route
            path="admin/events/:id/registrations"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminEventRegistrationsPage />
              </RequireRole>
            }
          />
          <Route
            path="admin/categories"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminCategoriesPage />
              </RequireRole>
            }
          />
          <Route
            path="admin/users"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminUsersPage />
              </RequireRole>
            }
          />
        </Route>

      </Routes>
    </BrowserRouter>
  )
}
