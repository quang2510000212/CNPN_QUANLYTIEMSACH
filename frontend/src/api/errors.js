/** Lấy thông điệp lỗi tiếng Việt từ phản hồi lỗi của API (xem api-contract.md). */
export function getErrorMessage(error, fallback = 'Đã xảy ra lỗi, vui lòng thử lại') {
  return error?.response?.data?.message || fallback
}

/** Chuyển fieldErrors của API sang định dạng setFields của antd Form. */
export function toFormFieldErrors(error) {
  const list = error?.response?.data?.fieldErrors
  if (!Array.isArray(list)) return []
  return list.map(({ field, message }) => ({ name: field, errors: [message] }))
}
