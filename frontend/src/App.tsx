import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { GuestOnly } from './auth/GuestOnly'
import { RequireAuth } from './auth/RequireAuth'
import { RequireRole } from './auth/RequireRole'
import { AppLayout } from './layouts/AppLayout'
import { PublicLayout } from './layouts/PublicLayout'
import { ForbiddenPage } from './components/ForbiddenPage'
import { NotFoundPage } from './components/NotFoundPage'
import { LoginPage } from './pages/auth/LoginPage'
import { RegisterPage } from './pages/auth/RegisterPage'
import { ForgotPasswordPage } from './pages/auth/ForgotPasswordPage'
import { ResetPasswordPage } from './pages/auth/ResetPasswordPage'
import { ProfilePage } from './pages/auth/ProfilePage'
import { HomePage } from './pages/discover/HomePage'
import { EventListPage } from './pages/discover/EventListPage'
import { EventDetailPage } from './pages/discover/EventDetailPage'
import { MyTicketsPage } from './pages/tickets/MyTicketsPage'
import { TicketDetailPage } from './pages/tickets/TicketDetailPage'
import { FeedbackPage } from './pages/tickets/FeedbackPage'
import { CashierLookupPage } from './pages/cashier/CashierLookupPage'
import { ConfirmPaymentPage } from './pages/cashier/ConfirmPaymentPage'
import { RefundListPage } from './pages/cashier/RefundListPage'
import { ConfirmRefundPage } from './pages/cashier/ConfirmRefundPage'
import { LedgerPage } from './pages/cashier/LedgerPage'
import { VoucherDetailPage } from './pages/cashier/VoucherDetailPage'
import { CheckinSelectPage } from './pages/checkin/CheckinSelectPage'
import { CheckinScanPage } from './pages/checkin/CheckinScanPage'
import { AdminDashboardPage } from './pages/admin/AdminDashboardPage'
import { AdminEventListPage } from './pages/admin/AdminEventListPage'
import { AdminEventFormPage } from './pages/admin/AdminEventFormPage'
import { AdminEventRegistrationsPage } from './pages/admin/AdminEventRegistrationsPage'
import { AdminCategoriesPage } from './pages/admin/AdminCategoriesPage'
import { AdminUsersPage } from './pages/admin/AdminUsersPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<PublicLayout />}>
          <Route index element={<HomePage />} />
          <Route path="su-kien" element={<EventListPage />} />
          <Route path="su-kien/:id" element={<EventDetailPage />} />
          <Route
            path="dang-nhap"
            element={
              <GuestOnly>
                <LoginPage />
              </GuestOnly>
            }
          />
          <Route
            path="dang-ky"
            element={
              <GuestOnly>
                <RegisterPage />
              </GuestOnly>
            }
          />
          <Route
            path="quen-mat-khau"
            element={
              <GuestOnly>
                <ForgotPasswordPage />
              </GuestOnly>
            }
          />
          <Route
            path="dat-lai-mat-khau/:token"
            element={
              <GuestOnly>
                <ResetPasswordPage />
              </GuestOnly>
            }
          />
        </Route>

        <Route
          element={
            <RequireAuth>
              <AppLayout />
            </RequireAuth>
          }
        >
          <Route path="ho-so" element={<ProfilePage />} />

          <Route
            path="ve-cua-toi"
            element={
              <RequireRole roles={['ATTENDEE']}>
                <MyTicketsPage />
              </RequireRole>
            }
          />
          <Route
            path="ve-cua-toi/:code"
            element={
              <RequireRole roles={['ATTENDEE']}>
                <TicketDetailPage />
              </RequireRole>
            }
          />
          <Route
            path="ve-cua-toi/:code/danh-gia"
            element={
              <RequireRole roles={['ATTENDEE']}>
                <FeedbackPage />
              </RequireRole>
            }
          />

          <Route
            path="thu-ngan"
            element={
              <RequireRole roles={['CASHIER']}>
                <CashierLookupPage />
              </RequireRole>
            }
          />
          <Route
            path="thu-ngan/thu/:code"
            element={
              <RequireRole roles={['CASHIER']}>
                <ConfirmPaymentPage />
              </RequireRole>
            }
          />
          <Route
            path="thu-ngan/hoan-tien"
            element={
              <RequireRole roles={['CASHIER']}>
                <RefundListPage />
              </RequireRole>
            }
          />
          <Route
            path="thu-ngan/hoan-tien/:code"
            element={
              <RequireRole roles={['CASHIER']}>
                <ConfirmRefundPage />
              </RequireRole>
            }
          />

          <Route
            path="so-thu-chi"
            element={
              <RequireRole roles={['CASHIER', 'ADMIN']}>
                <LedgerPage />
              </RequireRole>
            }
          />
          <Route
            path="so-thu-chi/:voucherCode"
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
            path="quan-tri"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminDashboardPage />
              </RequireRole>
            }
          />
          <Route
            path="quan-tri/su-kien"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminEventListPage />
              </RequireRole>
            }
          />
          <Route
            path="quan-tri/su-kien/:id"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminEventFormPage />
              </RequireRole>
            }
          />
          <Route
            path="quan-tri/su-kien/:id/dang-ky"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminEventRegistrationsPage />
              </RequireRole>
            }
          />
          <Route
            path="quan-tri/danh-muc"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminCategoriesPage />
              </RequireRole>
            }
          />
          <Route
            path="quan-tri/nguoi-dung"
            element={
              <RequireRole roles={['ADMIN']}>
                <AdminUsersPage />
              </RequireRole>
            }
          />
        </Route>

        <Route path="403" element={<ForbiddenPage />} />
        <Route path="*" element={<NotFoundPage />} />
        <Route path="home" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}
