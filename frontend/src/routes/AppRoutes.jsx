import { Route, Routes } from 'react-router-dom'
import AppLayout from '../layout/AppLayout.jsx'
import {
  BooksPage,
  ForbiddenPage,
  HomePage,
  LoansPage,
  NotFoundPage,
  ReadersPage,
  RolesPage,
  UsersPage,
} from '../pages/pages.jsx'

export default function AppRoutes() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route index element={<HomePage />} />
        <Route path="sach" element={<BooksPage />} />
        <Route path="doc-gia" element={<ReadersPage />} />
        <Route path="muon-tra" element={<LoansPage />} />
        <Route path="quan-tri/vai-tro" element={<RolesPage />} />
        <Route path="quan-tri/nguoi-dung" element={<UsersPage />} />
        <Route path="403" element={<ForbiddenPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
