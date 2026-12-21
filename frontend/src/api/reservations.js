import client from './client.js'

/** Đặt trước sách đã hết bản sẵn sàng (cần RESERVATION_OWN). */
export const createReservation = (bookId) =>
  client.post('/api/me/reservations', { bookId }).then((r) => r.data)

/** Danh sách đặt trước của chính mình -> Reservation[] */
export const fetchMyReservations = () => client.get('/api/me/reservations').then((r) => r.data)

/** Hủy đặt trước (WAITING hoặc READY). */
export const cancelReservation = (id) => client.delete(`/api/me/reservations/${id}`).then((r) => r.data)
