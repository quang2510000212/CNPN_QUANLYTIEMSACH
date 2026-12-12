import client, { API_URL } from './client.js'

/** params: { keyword, categoryId, authorId, publisherId, yearFrom, yearTo, available, page, size, sort } -> PageResponse<BookSummary> */
export const fetchBooks = (params) => client.get('/api/books', { params }).then((r) => r.data)

export const fetchBook = (id) => client.get(`/api/books/${id}`).then((r) => r.data)

/** data: { isbn, title, authorIds, categoryId, publisherId, publishYear, description, price } */
export const createBook = (data) => client.post('/api/books', data).then((r) => r.data)

export const updateBook = (id, data) => client.put(`/api/books/${id}`, data).then((r) => r.data)

export const deleteBook = (id) => client.delete(`/api/books/${id}`)

/** file: File (jpg/png, ≤ 2MB) -> { coverUrl } */
export const uploadCover = (id, file) => {
  const body = new FormData()
  body.append('file', file)
  return client.post(`/api/books/${id}/cover`, body).then((r) => r.data)
}

export const fetchSimilarBooks = (id, limit = 6) =>
  client.get(`/api/books/${id}/similar`, { params: { limit } }).then((r) => r.data)

/** coverUrl của API có thể là đường dẫn tương đối -> ghép với base URL. */
export const coverSrc = (coverUrl) => {
  if (!coverUrl) return undefined
  return /^(https?:|data:|blob:)/.test(coverUrl) ? coverUrl : `${API_URL}${coverUrl}`
}

export const fetchCopies = (bookId) => client.get(`/api/books/${bookId}/copies`).then((r) => r.data)

/** data: { barcode, shelfLocation } */
export const createCopy = (bookId, data) =>
  client.post(`/api/books/${bookId}/copies`, data).then((r) => r.data)

/** data: { shelfLocation, status } */
export const updateCopy = (id, data) => client.put(`/api/copies/${id}`, data).then((r) => r.data)

export const deleteCopy = (id) => client.delete(`/api/copies/${id}`)

/** Tải file xlsx mẫu import -> phản hồi axios (data: Blob) */
export const downloadImportTemplate = () => client.get('/api/books/import/template', { responseType: 'blob' })

/** file: File (.xlsx) -> { imported, skipped, errors: [{ row, message }] } */
export const importBooks = (file, skipErrors = false) => {
  const body = new FormData()
  body.append('file', file)
  return client.post('/api/books/import', body, { params: { skipErrors } }).then((r) => r.data)
}

/** params: bộ lọc như fetchBooks -> phản hồi axios (data: Blob xlsx) */
export const exportBooks = (params) => client.get('/api/books/export', { params, responseType: 'blob' })
