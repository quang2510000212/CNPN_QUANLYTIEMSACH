import client from './client.js'

export const fetchRoles = () => client.get('/api/admin/roles').then((r) => r.data)

export const createRole = (data) => client.post('/api/admin/roles', data).then((r) => r.data)

export const updateRole = (name, data) =>
  client.put(`/api/admin/roles/${encodeURIComponent(name)}`, data).then((r) => r.data)

export const deleteRole = (name) => client.delete(`/api/admin/roles/${encodeURIComponent(name)}`)

/** → { roles, permissions, matrix } */
export const fetchRolePermissions = () => client.get('/api/admin/role-permissions').then((r) => r.data)

export const saveRolePermissions = (role, permissions) =>
  client
    .put(`/api/admin/role-permissions/${encodeURIComponent(role)}`, { permissions })
    .then((r) => r.data)
