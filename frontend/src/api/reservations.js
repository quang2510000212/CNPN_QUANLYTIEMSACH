import client from './client.js'

/** Đặt trước sách đã hết bản sẵn sàng (cần RESERVATION_OWN). */
export const createReservation = (bookId) =>
  client.post('/api/me/reservations', { bookId }).then((r) => r.data)
