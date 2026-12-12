import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Statistic, Table } from 'antd'
import { fetchMyFines } from '../../api/me.js'
import { getErrorMessage } from '../../api/errors.js'
import { formatDate, formatMoney } from '../../utils/format.js'
import { FINE_REASONS, FINE_STATUS } from '../../utils/labels.jsx'

export default function FinesTab() {
  const [fines, setFines] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      setFines(await fetchMyFines())
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được danh sách phạt'))
    } finally {
      setLoading(false)
    }
  }, [])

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

  const unpaidTotal = fines.filter((f) => f.status === 'UNPAID').reduce((sum, f) => sum + f.amount, 0)

  const columns = [
    { title: 'Lý do', dataIndex: 'reason', render: (r) => FINE_REASONS[r] ?? r },
    { title: 'Sách', dataIndex: 'bookTitle' },
    { title: 'Số tiền', dataIndex: 'amount', align: 'right', render: formatMoney },
    { title: 'Trạng thái', dataIndex: 'status', render: (s) => FINE_STATUS[s] ?? s },
    { title: 'Ngày phát sinh', dataIndex: 'createdAt', render: formatDate },
  ]

  return (
    <>
      <Statistic
        title="Tổng tiền phạt chưa đóng"
        value={formatMoney(unpaidTotal)}
        styles={{ content: { color: unpaidTotal > 0 ? '#cf1322' : undefined } }}
        style={{ marginBottom: 16 }}
      />
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={fines}
        pagination={{ pageSize: 10, hideOnSinglePage: true }}
        locale={{ emptyText: 'Bạn không có khoản phạt nào' }}
      />
    </>
  )
}
