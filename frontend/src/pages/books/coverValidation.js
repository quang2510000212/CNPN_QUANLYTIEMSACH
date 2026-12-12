export const MAX_COVER_SIZE = 2 * 1024 * 1024
const COVER_TYPES = ['image/jpeg', 'image/png']

/** Trả về thông báo lỗi nếu file ảnh bìa không hợp lệ (jpg/png, ≤ 2MB), ngược lại null. */
export function validateCover(file) {
  if (!COVER_TYPES.includes(file.type)) return 'Ảnh bìa chỉ nhận định dạng JPG hoặc PNG'
  if (file.size > MAX_COVER_SIZE) return 'Ảnh bìa tối đa 2MB'
  return null
}
