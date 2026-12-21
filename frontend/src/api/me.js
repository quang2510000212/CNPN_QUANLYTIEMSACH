import client from './client.js'

/** Hồ sơ độc giả của chính mình (404 nếu không phải độc giả). */
export const fetchMyProfile = () => client.get('/api/me/profile').then((r) => r.data)

/** data: { fullName, phone } */
export const updateMyProfile = (data) => client.put('/api/me/profile', data).then((r) => r.data)

/** status: ACTIVE | RETURNED -> MyLoan[] */
export const fetchMyLoans = (status) =>
  client.get('/api/me/loans', { params: { status } }).then((r) => r.data)

/** Gia hạn một khoản mượn -> MyLoan đã cập nhật (400 nếu không được gia hạn). */
export const renewMyLoan = (loanItemId) =>
  client.post(`/api/me/loans/${loanItemId}/renew`).then((r) => r.data)

/** Các khoản phạt của chính mình -> Fine[] */
export const fetchMyFines = () => client.get('/api/me/fines').then((r) => r.data)

/** Gợi ý sách cho người dùng hiện tại -> BookSummary[] */
export const fetchRecommendations = (limit = 8) =>
  client.get('/api/me/recommendations', { params: { limit } }).then((r) => r.data)
