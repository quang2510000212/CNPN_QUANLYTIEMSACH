import { useState } from 'react'
import { Alert, Button, Card, Col, DatePicker, Row, Space, Typography } from 'antd'
import { FileExcelOutlined, FilePdfOutlined } from '@ant-design/icons'
import { downloadReport } from '../../api/reports.js'
import { getBlobErrorMessage, saveFile } from '../../utils/download.js'
import { validatePeriod } from './period.js'

const REPORTS = [
  { type: 'loans', title: 'Mượn trả theo kỳ', desc: 'Thống kê lượt mượn, trả trong kỳ đã chọn.', range: true, file: 'bao-cao-muon-tra' },
  { type: 'overdue', title: 'Quá hạn hiện tại', desc: 'Danh sách các khoản mượn đang quá hạn tại thời điểm xuất.', range: false, file: 'bao-cao-qua-han' },
  { type: 'fines', title: 'Tiền phạt theo kỳ', desc: 'Tổng tiền phạt phát sinh trong kỳ đã chọn.', range: true, file: 'bao-cao-tien-phat' },
]

function ReportCard({ report }) {
  const [range, setRange] = useState(null)
  const [busy, setBusy] = useState(null) // 'pdf' | 'xlsx' | null
  const [error, setError] = useState(null)

  const run = async (format) => {
    if (report.range) {
      const problem = validatePeriod(range)
      if (problem) {
        setError(problem)
        return
      }
    }
    setError(null)
    setBusy(format)
    try {
      const params = report.range
        ? { from: range[0].format('YYYY-MM-DD'), to: range[1].format('YYYY-MM-DD'), format }
        : { format }
      saveFile(await downloadReport(report.type, params), `${report.file}.${format}`)
    } catch (e) {
      setError(await getBlobErrorMessage(e, 'Không xuất được báo cáo'))
    } finally {
      setBusy(null)
    }
  }

  return (
    <Card title={report.title} style={{ height: '100%' }}>
      <Space direction="vertical" size="middle" style={{ width: '100%' }}>
        <Typography.Paragraph type="secondary" style={{ marginBottom: 0 }}>
          {report.desc}
        </Typography.Paragraph>
        {report.range && (
          <DatePicker.RangePicker
            format="DD/MM/YYYY"
            value={range}
            onChange={(v) => {
              setRange(v)
              setError(null)
            }}
            style={{ width: '100%' }}
            aria-label={`Kỳ báo cáo ${report.title}`}
          />
        )}
        <Space>
          <Button
            icon={<FilePdfOutlined />}
            loading={busy === 'pdf'}
            disabled={busy === 'xlsx'}
            onClick={() => run('pdf')}
          >
            PDF
          </Button>
          <Button
            icon={<FileExcelOutlined />}
            loading={busy === 'xlsx'}
            disabled={busy === 'pdf'}
            onClick={() => run('xlsx')}
          >
            Excel
          </Button>
        </Space>
        {error && <Alert type="error" showIcon message={error} />}
      </Space>
    </Card>
  )
}

export default function ExportReportsTab() {
  return (
    <Row gutter={[16, 16]}>
      {REPORTS.map((r) => (
        <Col key={r.type} xs={24} lg={8}>
          <ReportCard report={r} />
        </Col>
      ))}
    </Row>
  )
}
