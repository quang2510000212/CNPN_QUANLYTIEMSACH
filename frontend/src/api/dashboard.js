import client from './client.js'

/** -> { totalTitles, totalCopies, activeLoans, overdueLoans, activeReaders, unpaidFinesTotal } */
export const fetchDashboardSummary = () => client.get('/api/dashboard/summary').then((r) => r.data)

/** -> [{ month: "2026-01", count }] */
export const fetchLoansByMonth = (months = 12) =>
  client.get('/api/dashboard/loans-by-month', { params: { months } }).then((r) => r.data)

/** -> [{ bookId, title, count }] */
export const fetchTopBooks = (limit = 10) =>
  client.get('/api/dashboard/top-books', { params: { limit } }).then((r) => r.data)

/** -> [{ category, count }] */
export const fetchCategoryShare = () => client.get('/api/dashboard/category-share').then((r) => r.data)
