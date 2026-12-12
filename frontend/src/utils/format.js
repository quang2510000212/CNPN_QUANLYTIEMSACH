import dayjs from 'dayjs'

const moneyFormat = new Intl.NumberFormat('vi-VN')

/** 30000 -> "30.000 đ" */
export function formatMoney(value) {
  return `${moneyFormat.format(value ?? 0)} đ`
}

/** "2026-12-14" hoặc ISO datetime -> "14/12/2026" (rỗng nếu không có). */
export function formatDate(value) {
  return value ? dayjs(value).format('DD/MM/YYYY') : ''
}
