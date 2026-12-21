import { useEffect } from 'react'
import { Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import { setForbiddenHandler } from '../api/client.js'
import RequirePermission from '../auth/RequirePermission.jsx'
import AppLayout from '../layout/AppLayout.jsx'
import {
  ForbiddenPage,
  NotFoundPage,
} from '../pages/pages.jsx'
import UsersPage from '../pages/admin/users/UsersPage.jsx'
import AuditLogsPage from '../pages/admin/audit/AuditLogsPage.jsx'
import ProfilePage from '../pages/profile/ProfilePage.jsx'
import HomePage from '../pages/home/HomePage.jsx'
import BookDetailPage from '../pages/public/BookDetailPage.jsx'
import SearchPage from '../pages/public/SearchPage.jsx'
import BooksPage from '../pages/books/BooksPage.jsx'
import CatalogPage from '../pages/catalog/CatalogPage.jsx'
import ReadersPage from '../pages/readers/ReadersPage.jsx'
import FinesPage from '../pages/fines/FinesPage.jsx'
import LoanCreatePage from '../pages/loans/LoanCreatePage.jsx'
import LoanListPage from '../pages/loans/LoanListPage.jsx'
import ReturnPage from '../pages/loans/ReturnPage.jsx'
import ReportsPage from '../pages/reports/ReportsPage.jsx'
import RolesPage from '../pages/admin/roles/RolesPage.jsx'

const guard = (perm, page) => <RequirePermission perm={perm}>{page}</RequirePermission>

export default function AppRoutes() {
  const navigate = useNavigate()

  // 403 từ API -> trang /403
  useEffect(() => {
    setForbiddenHandler(() => navigate('/403'))
    return () => setForbiddenHandler(null)
  }, [navigate])

  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route index element={<HomePage />} />
        <Route path="tra-cuu" element={<SearchPage />} />
        <Route path="sach/:id" element={<BookDetailPage />} />
        <Route path="ca-nhan" element={guard(undefined, <ProfilePage />)} />
        <Route path="sach" element={guard('BOOK_VIEW', <BooksPage />)} />
        <Route path="danh-muc" element={guard('BOOK_MANAGE', <CatalogPage />)} />
        <Route path="doc-gia" element={guard('READER_VIEW', <ReadersPage />)} />
        <Route path="muon-tra" element={<Navigate to="/muon-tra/muon" replace />} />
        <Route path="muon-tra/muon" element={guard('LOAN_CREATE', <LoanCreatePage />)} />
        <Route path="muon-tra/tra" element={guard('LOAN_RETURN', <ReturnPage />)} />
        <Route path="muon-tra/phieu" element={guard('LOAN_CREATE', <LoanListPage />)} />
        <Route path="phat" element={guard('FINE_MANAGE', <FinesPage />)} />
        <Route path="bao-cao" element={guard('REPORT_VIEW', <ReportsPage />)} />
        <Route path="quan-tri/vai-tro" element={guard('ROLE_MANAGE', <RolesPage />)} />
        <Route path="quan-tri/nguoi-dung" element={guard('USER_MANAGE', <UsersPage />)} />
        <Route path="quan-tri/nhat-ky" element={guard('AUDIT_VIEW', <AuditLogsPage />)} />
        <Route path="403" element={<ForbiddenPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
