import { useState } from 'react'
import { Select, Switch, Table, Tabs, Tag, Space, Typography } from 'antd'
import dayjs from 'dayjs'
import { exportLoans, fetchLoans, fetchReservations } from '../../api/loans.js'
import { useAsync } from '../../hooks/useAsync.js'
import { ErrorAlert } from '../../components/PageState.jsx'
import Can from '../../auth/Can.jsx'
import ExportExcelButton from '../../components/ExportExcelButton.jsx'
import { formatDate } from '../../utils/format.js'
import { RESERVATION_STATUSES } from '../../utils/labels.js'
import { ReservationStatusTag } from '../../components/StatusTags.jsx'

const PAGE_SIZE = 10
const LOAN_STATUSES = [
  { value: 'ACTIVE', label: 'Đang mượn' },
  { value: 'RETURNED', label: 'Đã trả' },
]
const CONDITION_LABEL = { GOOD: 'Bình thường', DAMAGED: 'Hư hỏng', LOST: 'Mất sách' }

/** Hook phân trang server dùng chung cho hai tab. */
function usePagedList(fetcher, filters) {
  const [paging, setPaging] = useState({ page: 0, size: PAGE_SIZE })
  const filterKey = JSON.stringify(filters)
  const { data, loading, error, reload } = useAsync(
    () => fetcher({ ...JSON.parse(filterKey), page: paging.page, size: paging.size }),
    [fetcher, filterKey, paging],
    { initialData: { content: [], totalElements: 0 }, errorMessage: 'Không tải được danh sách' },
  )

  const pagination = {
    current: paging.page + 1,
    pageSize: paging.size,
    total: data.totalElements,
    showSizeChanger: false,
    onChange: (page, size) => setPaging({ page: page - 1, size }),
  }
  const resetPage = () => setPaging((p) => ({ ...p, page: 0 }))
  return { data, loading, error, reload, pagination, resetPage }
}

function itemStatus(item) {
  if (item.returnedAt) return <Tag color="success">Đã trả {formatDate(item.returnedAt)}</Tag>
  if (dayjs(item.dueDate).isBefore(dayjs(), 'day')) return <Tag color="error">Quá hạn</Tag>
  return <Tag color="processing">Đang mượn</Tag>
}

function LoansTab() {
  const [status, setStatus] = useState()
  const [overdue, setOverdue] = useState(false)
  const filters = { status, overdue: overdue || undefined }
  const { data, loading, error, reload, pagination, resetPage } = usePagedList(fetchLoans, filters)

  const columns = [
    { title: 'Mã phiếu', dataIndex: 'id', width: 100 },
    { title: 'Độc giả', dataIndex: 'reader', render: (r) => `${r?.fullName} (${r?.cardNumber})` },
    { title: 'Số sách', dataIndex: 'items', align: 'center', render: (items) => items.length },
    { title: 'Ngày lập', dataIndex: 'createdAt', render: formatDate },
    { title: 'Người lập', dataIndex: 'createdBy' },
  ]

  return (
    <>
      <Space style={{ marginBottom: 16 }} wrap>
        <Select
          allowClear
          placeholder="Trạng thái"
          style={{ width: 160, maxWidth: '100%' }}
          options={LOAN_STATUSES}
          value={status}
          onChange={(v) => {
            setStatus(v)
            resetPage()
          }}
        />
        <label>
          <Switch
            checked={overdue}
            onChange={(v) => {
              setOverdue(v)
              resetPage()
            }}
            style={{ marginRight: 8 }}
          />
          Chỉ phiếu quá hạn
        </label>
        <Can perm="REPORT_VIEW">
          <ExportExcelButton onExport={() => exportLoans(filters)} fallbackName="phieu-muon.xlsx" />
        </Can>
      </Space>
      <ErrorAlert message={error} onRetry={reload} />
      <Table
        scroll={{ x: 'max-content' }}
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data.content}
        pagination={pagination}
        locale={{ emptyText: 'Không có phiếu mượn nào' }}
        expandable={{
          expandedRowRender: (loan) => (
            <Table
              scroll={{ x: 'max-content' }}
              rowKey="id"
              size="small"
              pagination={false}
              dataSource={loan.items}
              columns={[
                { title: 'Tên sách', dataIndex: ['book', 'title'] },
                { title: 'Mã bản sao', dataIndex: 'copyBarcode' },
                { title: 'Hạn trả', dataIndex: 'dueDate', render: formatDate },
                { title: 'Trạng thái', key: 'status', render: (_, item) => itemStatus(item) },
                { title: 'Tình trạng sách', dataIndex: 'condition', render: (c) => CONDITION_LABEL[c] ?? '' },
              ]}
            />
          ),
        }}
      />
    </>
  )
}

function ReservationsTab() {
  const [status, setStatus] = useState()
  const { data, loading, error, reload, pagination, resetPage } = usePagedList(fetchReservations, { status })

  const columns = [
    { title: 'Sách', dataIndex: ['book', 'title'] },
    { title: 'Độc giả', dataIndex: 'reader', render: (r) => `${r?.fullName} (${r?.cardNumber})` },
    {
      title: 'Vị trí hàng đợi',
      dataIndex: 'queuePosition',
      render: (pos, r) => (r.status === 'WAITING' && pos ? `#${pos}` : ''),
    },
    { title: 'Trạng thái', key: 'status', render: (_, r) => <ReservationStatusTag reservation={r} /> },
    { title: 'Ngày đặt', dataIndex: 'createdAt', render: formatDate },
  ]

  return (
    <>
      <Select
        allowClear
        placeholder="Trạng thái"
        style={{ width: 200, marginBottom: 16 }}
        options={RESERVATION_STATUSES}
        value={status}
        onChange={(v) => {
          setStatus(v)
          resetPage()
        }}
      />
      <ErrorAlert message={error} onRetry={reload} />
      <Table
        scroll={{ x: 'max-content' }}
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data.content}
        pagination={pagination}
        locale={{ emptyText: 'Không có lượt đặt trước nào' }}
      />
    </>
  )
}

export default function LoanListPage() {
  return (
    <div>
      <Typography.Title level={3}>Phiếu mượn & đặt trước</Typography.Title>
      <Tabs
        items={[
          { key: 'loans', label: 'Phiếu mượn', children: <LoansTab /> },
          { key: 'reservations', label: 'Đặt trước', children: <ReservationsTab /> },
        ]}
      />
    </div>
  )
}
