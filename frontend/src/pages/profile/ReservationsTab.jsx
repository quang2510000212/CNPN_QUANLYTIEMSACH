import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Popconfirm, Table, message } from 'antd'
import { cancelReservation, fetchMyReservations } from '../../api/reservations.js'
import { getErrorMessage } from '../../api/errors.js'
import { formatDate } from '../../utils/format.js'
import { ReservationStatusTag } from '../../utils/labels.jsx'

const CANCELLABLE = ['WAITING', 'READY']

export default function ReservationsTab() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [cancellingId, setCancellingId] = useState(null)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      setItems(await fetchMyReservations())
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được danh sách đặt trước'))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const cancel = async (reservation) => {
    setCancellingId(reservation.id)
    try {
      await cancelReservation(reservation.id)
      setItems((list) => list.map((r) => (r.id === reservation.id ? { ...r, status: 'CANCELLED' } : r)))
      message.success('Đã hủy đặt trước')
    } catch (e) {
      message.error(getErrorMessage(e, 'Không hủy được đặt trước'))
    } finally {
      setCancellingId(null)
    }
  }

  if (error) {
    return (
      <Alert
        type="error"
        showIcon
        message={error}
        action={
          <Button size="small" onClick={load}>
            Thử lại
          </Button>
        }
      />
    )
  }

  const columns = [
    { title: 'Sách', dataIndex: ['book', 'title'] },
    {
      title: 'Vị trí hàng đợi',
      dataIndex: 'queuePosition',
      render: (pos, r) => (r.status === 'WAITING' && pos ? `#${pos}` : ''),
    },
    { title: 'Trạng thái', key: 'status', render: (_, r) => <ReservationStatusTag reservation={r} /> },
    { title: 'Ngày đặt', dataIndex: 'createdAt', render: formatDate },
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, r) =>
        CANCELLABLE.includes(r.status) ? (
          <Popconfirm
            title="Hủy đặt trước sách này?"
            okText="Hủy đặt trước"
            cancelText="Không"
            okButtonProps={{ danger: true }}
            onConfirm={() => cancel(r)}
          >
            <Button size="small" danger loading={cancellingId === r.id}>
              Hủy
            </Button>
          </Popconfirm>
        ) : null,
    },
  ]

  return (
    <Table
      rowKey="id"
      loading={loading}
      columns={columns}
      dataSource={items}
      pagination={{ pageSize: 10, hideOnSinglePage: true }}
      locale={{ emptyText: 'Bạn chưa đặt trước cuốn sách nào' }}
    />
  )
}
