import { useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert, Button, Input, Result, Select, Space, Statistic, Table, Typography, message } from 'antd'
import { DeleteOutlined } from '@ant-design/icons'
import { fetchLoanItemByBarcode, returnLoanItems } from '../../api/loans.js'
import { getErrorMessage } from '../../api/errors.js'
import { formatDate, formatMoney } from '../../utils/format.js'
import { CONDITIONS, FINE_REASONS } from '../../utils/labels.js'

const CONDITION_OPTIONS = Object.entries(CONDITIONS).map(([value, label]) => ({ value, label }))

export default function ReturnPage() {
  const [barcode, setBarcode] = useState('')
  const [scanning, setScanning] = useState(false)
  const [rows, setRows] = useState([])
  const [submitting, setSubmitting] = useState(false)
  const [submitError, setSubmitError] = useState(null)
  const [result, setResult] = useState(null) // { returned, fines }
  const inputRef = useRef(null)

  const scan = async () => {
    const code = barcode.trim()
    if (!code) return
    if (rows.some((r) => r.barcode === code)) {
      message.warning(`Mã ${code} đã có trong danh sách trả`)
      setBarcode('')
      return
    }
    setScanning(true)
    try {
      const data = await fetchLoanItemByBarcode(code)
      if (rows.some((r) => r.loanItemId === data.loanItem.id)) {
        message.warning(`Mã ${code} đã có trong danh sách trả`)
      } else {
        setRows((list) => [
          ...list,
          {
            loanItemId: data.loanItem.id,
            barcode: data.loanItem.copyBarcode ?? code,
            bookTitle: data.loanItem.book?.title,
            readerName: data.reader?.fullName,
            cardNumber: data.reader?.cardNumber,
            dueDate: data.loanItem.dueDate,
            overdueDays: data.overdueDays,
            estimatedFine: data.estimatedFine,
            condition: 'GOOD',
          },
        ])
      }
      setBarcode('')
    } catch (e) {
      message.error(getErrorMessage(e, `Không tìm thấy lượt mượn đang mở của mã ${code}`))
    } finally {
      setScanning(false)
      setTimeout(() => inputRef.current?.focus(), 0)
    }
  }

  const setCondition = (loanItemId, condition) =>
    setRows((list) => list.map((r) => (r.loanItemId === loanItemId ? { ...r, condition } : r)))

  const submit = async () => {
    setSubmitting(true)
    setSubmitError(null)
    try {
      setResult(await returnLoanItems(rows.map((r) => ({ loanItemId: r.loanItemId, condition: r.condition }))))
    } catch (e) {
      setSubmitError(getErrorMessage(e, 'Không xác nhận trả sách được'))
    } finally {
      setSubmitting(false)
    }
  }

  const reset = () => {
    setRows([])
    setResult(null)
    setBarcode('')
    setSubmitError(null)
  }

  if (result) {
    const total = result.fines.reduce((sum, f) => sum + f.amount, 0)
    return (
      <div>
        <Typography.Title level={3}>Trả sách</Typography.Title>
        <Result
          status="success"
          title={`Đã nhận trả ${result.returned.length} cuốn sách`}
          extra={
            <Button type="primary" onClick={reset}>
              Phiếu trả mới
            </Button>
          }
        />
        <Table
          scroll={{ x: 'max-content' }}
          rowKey="id"
          size="small"
          pagination={false}
          dataSource={result.returned}
          columns={[
            { title: 'Tên sách', dataIndex: ['book', 'title'] },
            { title: 'Mã bản sao', dataIndex: 'copyBarcode' },
            { title: 'Ngày trả', dataIndex: 'returnedAt', render: formatDate },
            { title: 'Tình trạng', dataIndex: 'condition', render: (c) => CONDITIONS[c] ?? c },
          ]}
        />
        <Typography.Title level={5} style={{ marginTop: 24 }}>
          Khoản phạt phát sinh
        </Typography.Title>
        {result.fines.length === 0 ? (
          <Alert type="success" showIcon message="Không phát sinh khoản phạt nào" />
        ) : (
          <>
            <Table
              scroll={{ x: 'max-content' }}
              rowKey="id"
              size="small"
              pagination={false}
              dataSource={result.fines}
              columns={[
                { title: 'Lý do', dataIndex: 'reason', render: (r) => FINE_REASONS[r] ?? r },
                { title: 'Sách', dataIndex: 'bookTitle' },
                { title: 'Số tiền', dataIndex: 'amount', align: 'right', render: formatMoney },
              ]}
            />
            <Space size="large" align="center" style={{ marginTop: 16 }}>
              <Statistic title="Tổng tiền phạt" value={formatMoney(total)} styles={{ content: { color: '#cf1322' } }} />
              <Link to="/phat">Đi tới màn hình thu phạt</Link>
            </Space>
          </>
        )}
      </div>
    )
  }

  const estimatedTotal = rows.reduce((sum, r) => sum + (r.estimatedFine ?? 0), 0)

  return (
    <div>
      <Typography.Title level={3}>Trả sách</Typography.Title>
      <Input
        ref={inputRef}
        autoFocus
        allowClear
        style={{ maxWidth: 420, marginBottom: 16 }}
        placeholder="Nhập hoặc quét barcode bản sao rồi nhấn Enter"
        value={barcode}
        disabled={scanning || submitting}
        onChange={(e) => setBarcode(e.target.value)}
        onPressEnter={scan}
      />
      <Table
        scroll={{ x: 'max-content' }}
        rowKey="loanItemId"
        pagination={false}
        dataSource={rows}
        locale={{ emptyText: 'Chưa có sách nào trong danh sách trả' }}
        columns={[
          { title: 'Sách', dataIndex: 'bookTitle' },
          { title: 'Mã bản sao', dataIndex: 'barcode' },
          { title: 'Độc giả', key: 'reader', render: (_, r) => `${r.readerName} (${r.cardNumber})` },
          { title: 'Hạn trả', dataIndex: 'dueDate', render: formatDate },
          {
            title: 'Số ngày trễ',
            dataIndex: 'overdueDays',
            align: 'right',
            render: (d) => (d > 0 ? <span style={{ color: '#cf1322' }}>{d}</span> : 0),
          },
          { title: 'Phạt dự kiến', dataIndex: 'estimatedFine', align: 'right', render: formatMoney },
          {
            title: 'Tình trạng',
            key: 'condition',
            width: 160,
            render: (_, r) => (
              <Select
                aria-label={`Tình trạng ${r.barcode}`}
                style={{ width: '100%' }}
                value={r.condition}
                options={CONDITION_OPTIONS}
                onChange={(v) => setCondition(r.loanItemId, v)}
              />
            ),
          },
          {
            title: '',
            key: 'remove',
            width: 80,
            render: (_, r) => (
              <Button
                size="small"
                danger
                icon={<DeleteOutlined />}
                aria-label={`Xóa ${r.barcode}`}
                onClick={() => setRows((list) => list.filter((x) => x.loanItemId !== r.loanItemId))}
              />
            ),
          },
        ]}
      />
      {rows.length > 0 && (
        <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>
          Phạt trễ hạn dự kiến: {formatMoney(estimatedTotal)}. Phạt hư hỏng/mất sách được tính khi xác nhận.
        </Typography.Paragraph>
      )}
      {submitError && <Alert type="error" showIcon style={{ margin: '16px 0' }} message={submitError} />}
      <Button
        type="primary"
        style={{ marginTop: 16 }}
        disabled={rows.length === 0}
        loading={submitting}
        onClick={submit}
      >
        Xác nhận trả
      </Button>
    </div>
  )
}
