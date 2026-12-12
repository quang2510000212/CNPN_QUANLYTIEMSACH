import { useCallback, useEffect, useRef, useState } from 'react'
import { Alert, Button, Popconfirm, Select, Space, Table, Typography, message } from 'antd'
import { fetchFineReceipt, fetchFines, payFine } from '../../api/fines.js'
import { fetchReaders } from '../../api/readers.js'
import { getErrorMessage } from '../../api/errors.js'
import { formatDate, formatMoney } from '../../utils/format.js'
import { FINE_REASONS, FINE_STATUS } from '../../utils/labels.jsx'

const PAGE_SIZE = 10
const STATUS_OPTIONS = [
  { value: 'UNPAID', label: 'Chưa đóng' },
  { value: 'PAID', label: 'Đã đóng' },
]

/** Lưu Blob PDF thành file bien-nhan-{id}.pdf. */
function saveBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 10000)
}

export default function FinesPage() {
  const [status, setStatus] = useState()
  const [readerId, setReaderId] = useState()
  const [readerOptions, setReaderOptions] = useState([])
  const [readerSearching, setReaderSearching] = useState(false)
  const [paging, setPaging] = useState({ page: 0, size: PAGE_SIZE })
  const [data, setData] = useState({ content: [], totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [busyId, setBusyId] = useState(null)
  const searchTimer = useRef(null)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      setData(await fetchFines({ status, readerId, page: paging.page, size: paging.size }))
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được danh sách khoản phạt'))
    } finally {
      setLoading(false)
    }
  }, [status, readerId, paging])

  useEffect(() => {
    load()
  }, [load])

  useEffect(() => () => clearTimeout(searchTimer.current), [])

  const searchReaders = (keyword) => {
    clearTimeout(searchTimer.current)
    if (!keyword.trim()) return
    searchTimer.current = setTimeout(async () => {
      setReaderSearching(true)
      try {
        const page = await fetchReaders({ keyword: keyword.trim(), page: 0, size: 20 })
        setReaderOptions(
          page.content.map((r) => ({ value: r.id, label: `${r.fullName} (${r.cardNumber})` })),
        )
      } catch (e) {
        message.error(getErrorMessage(e, 'Không tìm được độc giả'))
      } finally {
        setReaderSearching(false)
      }
    }, 300)
  }

  const resetPage = () => setPaging((p) => ({ ...p, page: 0 }))

  const pay = async (fine) => {
    setBusyId(fine.id)
    try {
      const updated = await payFine(fine.id)
      setData((d) => ({ ...d, content: d.content.map((f) => (f.id === fine.id ? { ...f, ...updated } : f)) }))
      message.success(`Đã thu ${formatMoney(fine.amount)}`)
    } catch (e) {
      message.error(getErrorMessage(e, 'Không thu được tiền phạt'))
    } finally {
      setBusyId(null)
    }
  }

  const downloadReceipt = async (fine) => {
    setBusyId(fine.id)
    try {
      saveBlob(await fetchFineReceipt(fine.id), `bien-nhan-${fine.id}.pdf`)
    } catch (e) {
      message.error(getErrorMessage(e, 'Không tải được biên nhận'))
    } finally {
      setBusyId(null)
    }
  }

  const columns = [
    { title: 'Mã', dataIndex: 'id', width: 70 },
    { title: 'Độc giả', dataIndex: 'reader', render: (r) => `${r?.fullName} (${r?.cardNumber})` },
    { title: 'Sách', dataIndex: 'bookTitle' },
    { title: 'Lý do', dataIndex: 'reason', render: (r) => FINE_REASONS[r] ?? r },
    { title: 'Số tiền', dataIndex: 'amount', align: 'right', render: formatMoney },
    { title: 'Trạng thái', dataIndex: 'status', render: (s) => FINE_STATUS[s] ?? s },
    { title: 'Ngày phát sinh', dataIndex: 'createdAt', render: formatDate },
    { title: 'Ngày thu', dataIndex: 'paidAt', render: formatDate },
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, fine) =>
        fine.status === 'UNPAID' ? (
          <Popconfirm
            title={`Thu ${formatMoney(fine.amount)} của ${fine.reader?.fullName}?`}
            okText="Thu tiền"
            cancelText="Hủy"
            onConfirm={() => pay(fine)}
          >
            <Button size="small" type="primary" loading={busyId === fine.id}>
              Thu tiền
            </Button>
          </Popconfirm>
        ) : (
          <Button size="small" loading={busyId === fine.id} onClick={() => downloadReceipt(fine)}>
            Biên nhận
          </Button>
        ),
    },
  ]

  return (
    <div>
      <Typography.Title level={3}>Khoản phạt</Typography.Title>
      <Space style={{ marginBottom: 16 }} wrap>
        <Select
          allowClear
          placeholder="Trạng thái"
          style={{ width: 160 }}
          options={STATUS_OPTIONS}
          value={status}
          onChange={(v) => {
            setStatus(v)
            resetPage()
          }}
        />
        <Select
          allowClear
          showSearch={{ filterOption: false, onSearch: searchReaders }}
          placeholder="Tìm độc giả (tên, mã thẻ, email)"
          style={{ width: 300 }}
          loading={readerSearching}
          options={readerOptions}
          value={readerId}
          notFoundContent="Nhập từ khóa để tìm độc giả"
          onChange={(v) => {
            setReaderId(v)
            resetPage()
          }}
        />
      </Space>
      {error && (
        <Alert
          type="error"
          showIcon
          style={{ marginBottom: 16 }}
          message={error}
          action={
            <Button size="small" onClick={load}>
              Thử lại
            </Button>
          }
        />
      )}
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data.content}
        locale={{ emptyText: 'Không có khoản phạt nào' }}
        pagination={{
          current: paging.page + 1,
          pageSize: paging.size,
          total: data.totalElements,
          showSizeChanger: false,
          onChange: (page, size) => setPaging({ page: page - 1, size }),
        }}
      />
    </div>
  )
}
