import client from './client.js'

/** params: { status, readerId, page, size } -> PageResponse<Fine> */
export const fetchFines = (params) => client.get('/api/fines', { params }).then((r) => r.data)

/** Thu tiền phạt -> Fine (PAID) */
export const payFine = (id) => client.post(`/api/fines/${id}/pay`).then((r) => r.data)

/** Tải biên nhận PDF -> Blob */
export const fetchFineReceipt = (id) =>
  client.get(`/api/fines/${id}/receipt`, { responseType: 'blob' }).then((r) => r.data)
