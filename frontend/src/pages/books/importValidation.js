export const MAX_IMPORT_SIZE = 5 * 1024 * 1024

/** Trả về thông báo lỗi nếu file không hợp lệ, ngược lại null. */
export function validateImportFile(file) {
  if (!/\.xlsx$/i.test(file.name ?? '')) return 'Chỉ nhận file .xlsx'
  if (file.size > MAX_IMPORT_SIZE) return 'File vượt quá 5MB'
  return null
}
