import { Tag } from 'antd'
import { formatDate } from '../utils/format.js'

/** Tag trạng thái khoản phạt: UNPAID | PAID. */
export function FineStatusTag({ status }) {
  if (status === 'UNPAID') return <Tag color="error">Chưa đóng</Tag>
  if (status === 'PAID') return <Tag color="success">Đã đóng</Tag>
  return <>{status}</>
}

/** Tag trạng thái đặt trước; READY kèm hạn nhận sách. */
export function ReservationStatusTag({ reservation }) {
  switch (reservation.status) {
    case 'WAITING':
      return <Tag color="processing">Đang chờ</Tag>
    case 'READY':
      return <Tag color="success">Sẵn sàng – nhận trước {formatDate(reservation.holdUntil)}</Tag>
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
