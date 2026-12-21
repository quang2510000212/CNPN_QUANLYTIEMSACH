import { useRef, useState } from 'react'
import { Alert, Button, Card, Descriptions, Input, Result, Space, Table, Tag, Typography, message } from 'antd'
import { DeleteOutlined } from '@ant-design/icons'
import { checkLoanEligibility, createLoan } from '../../api/loans.js'
import { getErrorMessage } from '../../api/errors.js'
import { formatDate } from '../../utils/format.js'

const READER_TYPES = { STUDENT: 'Sinh viên', LECTURER: 'Giảng viên' }

export default function LoanCreatePage() {
  const [cardNumber, setCardNumber] = useState('')
  const [checking, setChecking] = useState(false)
  const [checkError, setCheckError] = useState(null)
  const [check, setCheck] = useState(null) // kết quả GET /api/loans/check
  const [barcode, setBarcode] = useState('')
  const [barcodes, setBarcodes] = useState([])
  const [submitting, setSubmitting] = useState(false)
  const [submitError, setSubmitError] = useState(null)
  const [result, setResult] = useState(null) // Loan vừa lập
  const barcodeRef = useRef(null)

  const remaining = check ? Math.max(check.maxBooks - check.activeLoans, 0) : 0

  const reset = () => {
    setCardNumber('')
    setCheck(null)
    setCheckError(null)
    setBarcode('')
    setBarcodes([])
    setSubmitError(null)
    setResult(null)
  }

  const runCheck = async (value) => {
    const card = (value ?? cardNumber).trim()
    if (!card) return
    setChecking(true)
    setCheckError(null)
    setCheck(null)
    setBarcodes([])
    setSubmitError(null)
    try {
      setCheck(await checkLoanEligibility(card))
      setTimeout(() => barcodeRef.current?.focus(), 0)
    } catch (e) {
      setCheckError(getErrorMessage(e, 'Không kiểm tra được thẻ độc giả'))
    } finally {
      setChecking(false)
    }
  }

  const addBarcode = () => {
    const code = barcode.trim()
    if (!code) return
    if (barcodes.includes(code)) {
      message.warning(`Mã ${code} đã có trong danh sách`)
    } else if (barcodes.length >= remaining) {
      message.warning(`Độc giả chỉ còn được mượn tối đa ${remaining} cuốn`)
    } else {
      setBarcodes((list) => [...list, code])
    }
    setBarcode('')
  }

  const submit = async () => {
    setSubmitting(true)
    setSubmitError(null)
    try {
      setResult(await createLoan({ readerId: check.reader.id, barcodes }))
    } catch (e) {
      setSubmitError(getErrorMessage(e, 'Không lập được phiếu mượn'))
    } finally {
      setSubmitting(false)
    }
  }

  if (result) {
    return (
      <div>
        <Typography.Title level={3}>Lập phiếu mượn</Typography.Title>
        <Result
          status="success"
          title={`Đã lập phiếu mượn #${result.id}`}
          subTitle={`${result.reader?.fullName} (${result.reader?.cardNumber}) mượn ${result.items.length} cuốn`}
          extra={
            <Button type="primary" onClick={reset}>
              Phiếu mới
            </Button>
          }
        />
        <Table
          scroll={{ x: 'max-content' }}
          rowKey="id"
          pagination={false}
          dataSource={result.items}
          columns={[
            { title: 'Tên sách', dataIndex: ['book', 'title'] },
            { title: 'Mã bản sao', dataIndex: 'copyBarcode' },
            { title: 'Hạn trả', dataIndex: 'dueDate', render: formatDate },
          ]}
        />
      </div>
    )
  }

  return (
    <div>
      <Typography.Title level={3}>Lập phiếu mượn</Typography.Title>

      <Card title="Bước 1: Độc giả" style={{ marginBottom: 16 }}>
        <Input.Search
          autoFocus
          allowClear
          style={{ maxWidth: 420 }}
          placeholder="Nhập hoặc quét mã thẻ"
          enterButton="Kiểm tra"
          value={cardNumber}
          loading={checking}
          onChange={(e) => setCardNumber(e.target.value)}
          onSearch={runCheck}
        />
        {checkError && <Alert type="error" showIcon style={{ marginTop: 16 }} message={checkError} />}
        {check && (
          <div style={{ marginTop: 16 }}>
            <Descriptions bordered size="small" column={{ xs: 1, md: 2 }}>
              <Descriptions.Item label="Họ tên">{check.reader.fullName}</Descriptions.Item>
              <Descriptions.Item label="Mã thẻ">{check.reader.cardNumber}</Descriptions.Item>
              <Descriptions.Item label="Loại độc giả">
                {READER_TYPES[check.reader.type] ?? check.reader.type}
              </Descriptions.Item>
              <Descriptions.Item label="Hạn thẻ">{formatDate(check.reader.cardExpiry)}</Descriptions.Item>
              <Descriptions.Item label="Đang mượn">
                {check.activeLoans}/{check.maxBooks}
              </Descriptions.Item>
              <Descriptions.Item label="Khoản phạt chưa đóng">{check.unpaidFines}</Descriptions.Item>
              <Descriptions.Item label="Điều kiện mượn">
                {check.eligible ? <Tag color="success">Đủ điều kiện</Tag> : <Tag color="error">Không đủ điều kiện</Tag>}
              </Descriptions.Item>
            </Descriptions>
            {!check.eligible && (
              <Alert
                type="error"
                showIcon
                style={{ marginTop: 12 }}
                message="Độc giả chưa đủ điều kiện mượn sách"
                description={
                  <ul style={{ margin: 0, paddingLeft: 20 }}>
                    {check.reasons.map((reason) => (
                      <li key={reason}>{reason}</li>
                    ))}
                  </ul>
                }
              />
            )}
          </div>
        )}
      </Card>

      {check?.eligible && (
        <Card title={`Bước 2: Sách mượn (còn được mượn ${remaining} cuốn)`}>
          <Input
            ref={barcodeRef}
            allowClear
            style={{ maxWidth: 420, marginBottom: 16 }}
            placeholder="Nhập hoặc quét barcode bản sao rồi nhấn Enter"
            value={barcode}
            disabled={submitting}
            onChange={(e) => setBarcode(e.target.value)}
            onPressEnter={addBarcode}
          />
          <Table
            scroll={{ x: 'max-content' }}
            rowKey={(code) => code}
            size="small"
            pagination={false}
            dataSource={barcodes}
            locale={{ emptyText: 'Chưa có sách nào trong phiếu' }}
            columns={[
              { title: 'STT', key: 'index', width: 64, render: (_, __, i) => i + 1 },
              { title: 'Mã bản sao (barcode)', render: (code) => code },
              {
                title: 'Thao tác',
                key: 'remove',
                width: 100,
                render: (_, code) => (
                  <Button
                    size="small"
                    danger
                    icon={<DeleteOutlined />}
                    aria-label={`Xóa ${code}`}
                    onClick={() => setBarcodes((list) => list.filter((c) => c !== code))}
                  >
                    Xóa
                  </Button>
                ),
              },
            ]}
          />
          {submitError && <Alert type="error" showIcon style={{ marginTop: 16 }} message={submitError} />}
          <Space style={{ marginTop: 16 }}>
            <Button type="primary" disabled={barcodes.length === 0} loading={submitting} onClick={submit}>
              Lập phiếu
            </Button>
            <Button onClick={reset} disabled={submitting}>
              Làm lại
            </Button>
          </Space>
        </Card>
      )}
    </div>
  )
}
