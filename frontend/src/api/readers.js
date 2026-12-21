import client from './client.js'

/** params: { keyword, type, status, page, size } -> PageResponse<Reader> */
export const fetchReaders = (params) => client.get('/api/readers', { params }).then((r) => r.data)

/** data: { fullName, email, phone, type, cardExpiry } */
export const createReader = (data) => client.post('/api/readers', data).then((r) => r.data)

export const updateReader = (id, data) => client.put(`/api/readers/${id}`, data).then((r) => r.data)

export const extendReaderCard = (id, months) =>
  client.put(`/api/readers/${id}/extend`, { months }).then((r) => r.data)

export const setReaderLocked = (id, locked) =>
  client.put(`/api/readers/${id}/lock`, { locked }).then((r) => r.data)

/** params: bộ lọc như fetchReaders -> phản hồi axios (data: Blob xlsx) */
export const exportReaders = (params) => client.get('/api/readers/export', { params, responseType: 'blob' })
