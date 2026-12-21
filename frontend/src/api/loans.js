import client from './client.js'

/** Kiểm tra điều kiện mượn theo mã thẻ -> { reader, eligible, reasons[], activeLoans, maxBooks, unpaidFines } */
export const checkLoanEligibility = (cardNumber) =>
  client.get('/api/loans/check', { params: { cardNumber } }).then((r) => r.data)

/** data: { readerId, barcodes[] } -> Loan */
export const createLoan = (data) => client.post('/api/loans', data).then((r) => r.data)

/** params: { readerId, status, overdue, page, size } -> PageResponse<Loan> */
export const fetchLoans = (params) => client.get('/api/loans', { params }).then((r) => r.data)

/** params: { status, page, size } -> PageResponse<Reservation> */
export const fetchReservations = (params) => client.get('/api/reservations', { params }).then((r) => r.data)

/** Tra khoản mượn đang mở theo barcode -> { loanItem, loan, reader, overdueDays, estimatedFine } */
export const fetchLoanItemByBarcode = (barcode) =>
  client.get(`/api/loan-items/by-barcode/${encodeURIComponent(barcode)}`).then((r) => r.data)

/** items: [{ loanItemId, condition: GOOD|DAMAGED|LOST }] -> { returned: LoanItem[], fines: Fine[] } */
export const returnLoanItems = (items) => client.post('/api/loans/return', { items }).then((r) => r.data)

/** params: { status, overdue } -> phản hồi axios (data: Blob xlsx) */
export const exportLoans = (params) => client.get('/api/loans/export', { params, responseType: 'blob' })
