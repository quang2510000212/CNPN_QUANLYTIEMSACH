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
