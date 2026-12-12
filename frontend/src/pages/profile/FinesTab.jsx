import { Statistic, Table } from 'antd'
import { fetchMyFines } from '../../api/me.js'
import { useAsync } from '../../hooks/useAsync.js'
import { formatDate, formatMoney } from '../../utils/format.js'
import { FINE_REASONS } from '../../utils/labels.js'
import { FineStatusTag } from '../../components/StatusTags.jsx'
import { ErrorAlert } from '../../components/PageState.jsx'

export default function FinesTab() {
  const { data: fines, loading, error, reload: load } = useAsync(fetchMyFines, [], {
    initialData: [],
    errorMessage: 'Không tải được danh sách phạt',
  })

  if (error) {
    return (
      <ErrorAlert message={error} onRetry={load} />
    )
  }

  const unpaidTotal = fines.filter((f) => f.status === 'UNPAID').reduce((sum, f) => sum + f.amount, 0)

  const columns = [
    { title: 'Lý do', dataIndex: 'reason', render: (r) => FINE_REASONS[r] ?? r },
    { title: 'Sách', dataIndex: 'bookTitle' },
    { title: 'Số tiền', dataIndex: 'amount', align: 'right', render: formatMoney },
    { title: 'Trạng thái', dataIndex: 'status', render: (s) => <FineStatusTag status={s} /> },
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
        scroll={{ x: 'max-content' }}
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
