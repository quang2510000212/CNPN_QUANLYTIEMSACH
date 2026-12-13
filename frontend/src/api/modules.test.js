import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('./client.js', () => ({
  API_URL: 'http://api.test',
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn(),
  },
}))

import client from './client.js'
import * as auditLogs from './auditLogs.js'
import * as books from './books.js'
import * as catalog from './catalog.js'
import * as dashboard from './dashboard.js'
import * as fines from './fines.js'
import * as loanRules from './loanRules.js'
import * as loans from './loans.js'
import * as me from './me.js'
import * as notifications from './notifications.js'
import * as readers from './readers.js'
import * as reports from './reports.js'
import * as reservations from './reservations.js'
import * as roles from './roles.js'
import * as users from './users.js'

beforeEach(() => {
  vi.clearAllMocks()
  for (const m of ['get', 'post', 'put', 'delete']) client[m].mockResolvedValue({ data: 'DATA' })
})

// [tên hàm, đối số, method, url, kiểm tra thêm]
const cases = [
  [auditLogs.fetchAuditLogs, [{ page: 0 }], 'get', '/api/admin/audit-logs'],
  [books.fetchBooks, [{ keyword: 'a' }], 'get', '/api/books'],
  [books.fetchBook, [5], 'get', '/api/books/5'],
  [books.createBook, [{ title: 't' }], 'post', '/api/books'],
  [books.updateBook, [5, { title: 't' }], 'put', '/api/books/5'],
  [books.deleteBook, [5], 'delete', '/api/books/5'],
  [books.fetchSimilarBooks, [5], 'get', '/api/books/5/similar'],
  [books.fetchCopies, [5], 'get', '/api/books/5/copies'],
  [books.createCopy, [5, { barcode: 'x' }], 'post', '/api/books/5/copies'],
  [books.updateCopy, [9, { status: 'LOST' }], 'put', '/api/copies/9'],
  [books.deleteCopy, [9], 'delete', '/api/copies/9'],
  [books.downloadImportTemplate, [], 'get', '/api/books/import/template'],
  [books.exportBooks, [{ keyword: 'a' }], 'get', '/api/books/export'],
  [catalog.fetchCatalog, ['authors'], 'get', '/api/authors'],
  [catalog.createCatalogItem, ['categories', { name: 'n' }], 'post', '/api/categories'],
  [catalog.updateCatalogItem, ['publishers', 3, { name: 'n' }], 'put', '/api/publishers/3'],
  [catalog.deleteCatalogItem, ['authors', 3], 'delete', '/api/authors/3'],
  [dashboard.fetchDashboardSummary, [], 'get', '/api/dashboard/summary'],
  [dashboard.fetchLoansByMonth, [6], 'get', '/api/dashboard/loans-by-month'],
  [dashboard.fetchTopBooks, [5], 'get', '/api/dashboard/top-books'],
  [dashboard.fetchCategoryShare, [], 'get', '/api/dashboard/category-share'],
  [fines.fetchFines, [{ status: 'PAID' }], 'get', '/api/fines'],
  [fines.payFine, [4], 'post', '/api/fines/4/pay'],
  [fines.fetchFineReceipt, [4], 'get', '/api/fines/4/receipt'],
  [loanRules.fetchLoanRules, [], 'get', '/api/loan-rules'],
  [loanRules.updateLoanRules, [{ loanDays: 14 }], 'put', '/api/loan-rules'],
  [loans.checkLoanEligibility, ['TV001'], 'get', '/api/loans/check'],
  [loans.createLoan, [{ readerId: 1, barcodes: ['a'] }], 'post', '/api/loans'],
  [loans.fetchLoans, [{ page: 0 }], 'get', '/api/loans'],
  [loans.fetchReservations, [{ page: 0 }], 'get', '/api/reservations'],
  [loans.fetchLoanItemByBarcode, ['a b/c'], 'get', '/api/loan-items/by-barcode/a%20b%2Fc'],
  [loans.returnLoanItems, [[{ loanItemId: 1 }]], 'post', '/api/loans/return'],
  [loans.exportLoans, [{}], 'get', '/api/loans/export'],
  [me.fetchMyProfile, [], 'get', '/api/me/profile'],
  [me.updateMyProfile, [{ fullName: 'a' }], 'put', '/api/me/profile'],
  [me.fetchMyLoans, ['ACTIVE'], 'get', '/api/me/loans'],
  [me.renewMyLoan, [7], 'post', '/api/me/loans/7/renew'],
  [me.fetchMyFines, [], 'get', '/api/me/fines'],
  [me.fetchRecommendations, [], 'get', '/api/me/recommendations'],
  [notifications.fetchNotifications, [{ page: 0 }], 'get', '/api/notifications'],
  [notifications.fetchUnreadCount, [], 'get', '/api/notifications/unread-count'],
  [notifications.markNotificationRead, [2], 'post', '/api/notifications/2/read'],
  [notifications.markAllNotificationsRead, [], 'post', '/api/notifications/read-all'],
  [readers.fetchReaders, [{ keyword: 'a' }], 'get', '/api/readers'],
  [readers.createReader, [{ fullName: 'a' }], 'post', '/api/readers'],
  [readers.updateReader, [1, { fullName: 'a' }], 'put', '/api/readers/1'],
  [readers.extendReaderCard, [1, 12], 'put', '/api/readers/1/extend'],
  [readers.setReaderLocked, [1, true], 'put', '/api/readers/1/lock'],
  [readers.exportReaders, [{}], 'get', '/api/readers/export'],
  [reports.downloadReport, ['loans', { format: 'pdf' }], 'get', '/api/reports/loans'],
  [reservations.createReservation, [3], 'post', '/api/me/reservations'],
  [reservations.fetchMyReservations, [], 'get', '/api/me/reservations'],
  [reservations.cancelReservation, [3], 'delete', '/api/me/reservations/3'],
  [roles.fetchRoles, [], 'get', '/api/admin/roles'],
  [roles.createRole, [{ name: 'X' }], 'post', '/api/admin/roles'],
  [roles.updateRole, ['A B', { description: 'd' }], 'put', '/api/admin/roles/A%20B'],
  [roles.deleteRole, ['X'], 'delete', '/api/admin/roles/X'],
  [roles.fetchRolePermissions, [], 'get', '/api/admin/role-permissions'],
  [roles.saveRolePermissions, ['LIBRARIAN', ['BOOK_VIEW']], 'put', '/api/admin/role-permissions/LIBRARIAN'],
  [users.fetchUsers, [{ search: 'a' }], 'get', '/api/admin/users'],
  [users.createUser, [{ username: 'a' }], 'post', '/api/admin/users'],
  [users.updateUser, ['u1', { email: 'e' }], 'put', '/api/admin/users/u1'],
  [users.setUserEnabled, ['u1', false], 'put', '/api/admin/users/u1/enabled'],
  [users.setUserRoles, ['u1', ['READER']], 'put', '/api/admin/users/u1/roles'],
  [users.resetUserPassword, ['u1'], 'post', '/api/admin/users/u1/reset-password'],
]

describe('api modules gọi đúng method và URL', () => {
  it.each(cases)('%o', async (fn, args, method, url) => {
    await fn(...args)
    expect(client[method]).toHaveBeenCalledTimes(1)
    expect(client[method].mock.calls[0][0]).toBe(url)
  })

  it('hàm GET trả về response.data', async () => {
    expect(await books.fetchBook(1)).toBe('DATA')
    expect(await roles.createRole({ name: 'X' })).toBe('DATA')
  })

  it('tham số truy vấn được truyền qua params', async () => {
    await loans.checkLoanEligibility('TV001')
    expect(client.get).toHaveBeenCalledWith('/api/loans/check', { params: { cardNumber: 'TV001' } })
    await me.fetchMyLoans('RETURNED')
    expect(client.get).toHaveBeenCalledWith('/api/me/loans', { params: { status: 'RETURNED' } })
  })

  it('tải file dùng responseType blob', async () => {
    await reports.downloadReport('overdue', { format: 'xlsx' })
    expect(client.get).toHaveBeenCalledWith('/api/reports/overdue', {
      params: { format: 'xlsx' },
      responseType: 'blob',
    })
  })

  it('uploadCover gửi FormData có trường file', async () => {
    const file = new File(['x'], 'bia.png', { type: 'image/png' })
    await books.uploadCover(5, file)
    const [url, body] = client.post.mock.calls[0]
    expect(url).toBe('/api/books/5/cover')
    expect(body).toBeInstanceOf(FormData)
    expect(body.get('file')).toBeInstanceOf(File)
  })

  it('importBooks gửi file kèm skipErrors', async () => {
    const file = new File(['x'], 'sach.xlsx')
    await books.importBooks(file, true)
    const [url, body, config] = client.post.mock.calls[0]
    expect(url).toBe('/api/books/import')
    expect(body.get('file')).toBeInstanceOf(File)
    expect(config).toEqual({ params: { skipErrors: true } })
    await books.importBooks(file)
    expect(client.post.mock.calls[1][2]).toEqual({ params: { skipErrors: false } })
  })

  it('coverSrc ghép base URL cho đường dẫn tương đối', () => {
    expect(books.coverSrc(null)).toBeUndefined()
    expect(books.coverSrc('/uploads/a.png')).toBe('http://api.test/uploads/a.png')
    expect(books.coverSrc('https://cdn/x.png')).toBe('https://cdn/x.png')
    expect(books.coverSrc('data:image/png;base64,AA')).toBe('data:image/png;base64,AA')
  })
})
