import client from './client.js'

/** Hồ sơ độc giả của chính mình (404 nếu không phải độc giả). */
export const fetchMyProfile = () => client.get('/api/me/profile').then((r) => r.data)

/** data: { fullName, phone } */
export const updateMyProfile = (data) => client.put('/api/me/profile', data).then((r) => r.data)
