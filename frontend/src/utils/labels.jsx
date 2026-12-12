import { Tag } from 'antd'
import { formatDate } from './format.js'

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

/** Tag trạng thái đặt trước; READY kèm hạn nhận sách. */
export function ReservationStatusTag({ reservation }) {
  switch (reservation.status) {
    case 'WAITING':
      return <Tag color="processing">Đang chờ</Tag>
    case 'READY':
      return (
        <Tag color="success">
          Sẵn sàng – nhận trước {formatDate(reservation.holdUntil)}
        </Tag>
      )
    case 'FULFILLED':
      return <Tag>Đã nhận sách</Tag>
    case 'CANCELLED':
      return <Tag>Đã hủy</Tag>
    case 'EXPIRED':
      return <Tag color="warning">Hết hạn</Tag>
    default:
      return <Tag>{reservation.status}</Tag>
  }
}

export const RESERVATION_STATUSES = [
  { value: 'WAITING', label: 'Đang chờ' },
  { value: 'READY', label: 'Sẵn sàng' },
  { value: 'FULFILLED', label: 'Đã nhận sách' },
  { value: 'CANCELLED', label: 'Đã hủy' },
  { value: 'EXPIRED', label: 'Hết hạn' },
]
