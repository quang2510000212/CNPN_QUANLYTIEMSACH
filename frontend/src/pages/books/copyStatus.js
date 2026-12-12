export const COPY_STATUS = {
  AVAILABLE: { label: 'Sẵn sàng', color: 'green' },
  BORROWED: { label: 'Đang mượn', color: 'blue' },
  RESERVED: { label: 'Đã đặt trước', color: 'gold' },
  DAMAGED: { label: 'Hư hỏng', color: 'orange' },
  LOST: { label: 'Mất', color: 'red' },
}

/** Trạng thái được chọn tay (không đổi sang/khỏi BORROWED). */
export const EDITABLE_STATUSES = ['AVAILABLE', 'RESERVED', 'DAMAGED', 'LOST']
