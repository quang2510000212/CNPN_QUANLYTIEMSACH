import { Tag } from 'antd'

export const FINE_REASONS = { OVERDUE: 'Trả trễ', DAMAGED: 'Hư hỏng', LOST: 'Làm mất' }

export const FINE_STATUS = {
  UNPAID: <Tag color="error">Chưa đóng</Tag>,
  PAID: <Tag color="success">Đã đóng</Tag>,
}

export const CONDITIONS = {
  GOOD: 'Bình thường',
  DAMAGED: 'Hư hỏng',
  LOST: 'Mất sách',
}
