import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Table, Tag } from 'antd'
import { fetchMyLoans } from '../../api/me.js'
import { getErrorMessage } from '../../api/errors.js'
import { formatDate } from '../../utils/format.js'
import BookCover from '../books/BookCover.jsx'

/** Tag số ngày còn lại / quá hạn của khoản mượn đang mở. */
export function DueTag({ loan }) {
  const days = Math.abs(loan.daysLeft ?? 0)
  if (loan.overdue) return <Tag color="error">Quá hạn {days} ngày</Tag>
  return <Tag color={days <= 2 ? 'warning' : 'success'}>Còn {days} ngày</Tag>
}

/** status: ACTIVE (sách đang mượn) | RETURNED (lịch sử). */
export default function LoansTab({ status }) {
  const active = status === 'ACTIVE'
  const [loans, setLoans] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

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
