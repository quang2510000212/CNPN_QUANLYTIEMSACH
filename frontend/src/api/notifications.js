import client from './client.js'

/** params: { unreadOnly, page, size } -> PageResponse<{ id, type, title, message, read, createdAt }> */
export const fetchNotifications = (params) => client.get('/api/notifications', { params }).then((r) => r.data)

/** -> { count } */
export const fetchUnreadCount = () => client.get('/api/notifications/unread-count').then((r) => r.data)

export const markNotificationRead = (id) => client.post(`/api/notifications/${id}/read`)

export const markAllNotificationsRead = () => client.post('/api/notifications/read-all')
