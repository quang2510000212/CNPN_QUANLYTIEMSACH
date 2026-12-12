import client from './client.js'

/** params: { search, role, enabled, page, size } -> PageResponse */
export const fetchUsers = (params) => client.get('/api/admin/users', { params }).then((r) => r.data)

export const createUser = (data) => client.post('/api/admin/users', data).then((r) => r.data)

export const updateUser = (id, data) => client.put(`/api/admin/users/${id}`, data).then((r) => r.data)

export const setUserEnabled = (id, enabled) =>
  client.put(`/api/admin/users/${id}/enabled`, { enabled }).then((r) => r.data)

export const setUserRoles = (id, roles) =>
  client.put(`/api/admin/users/${id}/roles`, { roles }).then((r) => r.data)

export const resetUserPassword = (id) => client.post(`/api/admin/users/${id}/reset-password`)
