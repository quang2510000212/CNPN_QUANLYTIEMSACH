import client from './client.js'

/** params: { username, action, from, to, page, size } -> PageResponse */
export const fetchAuditLogs = (params) =>
  client.get('/api/admin/audit-logs', { params }).then((r) => r.data)
