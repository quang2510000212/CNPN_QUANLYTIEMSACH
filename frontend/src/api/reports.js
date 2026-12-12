import client from './client.js'

/**
 * Tải báo cáo -> phản hồi axios (data: Blob).
 * type: 'loans' | 'overdue' | 'fines'; params: { from, to (YYYY-MM-DD), format: 'pdf' | 'xlsx' }
 * (overdue không cần from/to).
 */
export const downloadReport = (type, params) =>
  client.get(`/api/reports/${type}`, { params, responseType: 'blob' })
