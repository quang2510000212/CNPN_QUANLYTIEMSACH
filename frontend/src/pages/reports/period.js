export const MAX_PERIOD_DAYS = 366

/** Trả về thông báo lỗi nếu kỳ không hợp lệ, ngược lại null. */
export function validatePeriod(range) {
  if (!range?.[0] || !range?.[1]) return 'Vui lòng chọn kỳ báo cáo'
  if (range[1].diff(range[0], 'day') + 1 > MAX_PERIOD_DAYS) return `Kỳ báo cáo tối đa ${MAX_PERIOD_DAYS} ngày`
  return null
}
