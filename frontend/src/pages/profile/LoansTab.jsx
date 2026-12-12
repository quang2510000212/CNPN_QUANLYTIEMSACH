import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Popconfirm, Table, Tag, Tooltip, message } from 'antd'
import { fetchMyLoans, renewMyLoan } from '../../api/me.js'
import { getErrorMessage } from '../../api/errors.js'
import { formatDate } from '../../utils/format.js'
import BookCover from '../books/BookCover.jsx'

/** Tag số ngày còn lại / quá hạn của khoản mượn đang mở. */
export function DueTag({ loan }) {
  const days = Math.abs(loan.daysLeft ?? 0)
  if (loan.overdue) return <Tag color="error">Quá hạn {days} ngày</Tag>
  return <Tag color={days <= 2 ? 'warning' : 'success'}>Còn {days} ngày</Tag>
}

function renewBlockedReason(loan) {
  if (loan.overdue) return 'Sách đã quá hạn nên không thể gia hạn'
  return 'Không thể gia hạn: đã hết số lần gia hạn hoặc có người đang đặt trước'
}

/** status: ACTIVE (sách đang mượn) | RETURNED (lịch sử). */
export default function LoansTab({ status }) {
  const active = status === 'ACTIVE'
  const [loans, setLoans] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [renewingId, setRenewingId] = useState(null)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      setLoans(await fetchMyLoans(status))
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được danh sách mượn'))
    } finally {
      setLoading(false)
    }
  }, [status])

  useEffect(() => {
    load()
  }, [load])

  const renew = async (loan) => {
    setRenewingId(loan.loanItemId)
    try {
      const updated = await renewMyLoan(loan.loanItemId)
      setLoans((list) => list.map((l) => (l.loanItemId === loan.loanItemId ? { ...l, ...updated } : l)))
      message.success(`Đã gia hạn sách "${loan.book?.title}", hạn trả mới ${formatDate(updated?.dueDate)}`)
    } catch (e) {
      message.error(getErrorMessage(e, 'Không gia hạn được sách'))
    } finally {
      setRenewingId(null)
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
    { title: 'Bìa', dataIndex: 'book', width: 64, render: (book) => <BookCover book={book} /> },
    { title: 'Tên sách', dataIndex: ['book', 'title'] },
    { title: 'Mã bản sao', dataIndex: 'copyBarcode' },
    { title: 'Ngày mượn', dataIndex: 'borrowedAt', render: formatDate },
    active
      ? { title: 'Hạn trả', dataIndex: 'dueDate', render: formatDate }
      : { title: 'Ngày trả', dataIndex: 'returnedAt', render: formatDate },
    active
      ? { title: 'Tình trạng', key: 'due', render: (_, loan) => <DueTag loan={loan} /> }
      : { title: 'Hạn trả', dataIndex: 'dueDate', render: formatDate },
  ]
  if (active) {
    columns.push({
      title: 'Thao tác',
      key: 'actions',
      render: (_, loan) =>
        loan.canRenew ? (
          <Popconfirm
            title="Gia hạn sách này?"
            okText="Gia hạn"
            cancelText="Hủy"
            onConfirm={() => renew(loan)}
          >
            <Button size="small" loading={renewingId === loan.loanItemId}>
              Gia hạn
            </Button>
          </Popconfirm>
        ) : (
          <Tooltip title={renewBlockedReason(loan)}>
            <span>
              <Button size="small" disabled>
                Gia hạn
              </Button>
            </span>
          </Tooltip>
        ),
    })
  }

  return (
    <Table
      rowKey="loanItemId"
      loading={loading}
      columns={columns}
      dataSource={loans}
      pagination={{ pageSize: 10, hideOnSinglePage: true }}
      locale={{ emptyText: active ? 'Bạn chưa mượn cuốn sách nào' : 'Chưa có lịch sử mượn' }}
    />
  )
}
