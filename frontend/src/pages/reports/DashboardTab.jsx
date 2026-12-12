import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Card, Col, Empty, Row, Skeleton, Statistic } from 'antd'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import {
  fetchCategoryShare,
  fetchDashboardSummary,
  fetchLoansByMonth,
  fetchTopBooks,
} from '../../api/dashboard.js'
import { getErrorMessage } from '../../api/errors.js'
import { formatMoney } from '../../utils/format.js'

const COLORS = ['#1677ff', '#13a8a8', '#fa8c16', '#722ed1', '#52c41a', '#eb2f96', '#faad14', '#2f54eb', '#a0d911', '#8c8c8c']
const PRIMARY = COLORS[0]
const SECONDARY = COLORS[1]

/** "2026-01" -> "01/2026" */
export const formatMonth = (month) => {
  const m = /^(\d{4})-(\d{2})/.exec(month ?? '')
  return m ? `${m[2]}/${m[1]}` : (month ?? '')
}

/** Tải dữ liệu một khối, có trạng thái loading/lỗi riêng và thử lại. */
function useBlock(fetcher) {
  const [state, setState] = useState({ data: null, loading: true, error: null })
  const load = useCallback(() => {
    let cancelled = false
    setState((s) => ({ ...s, loading: true, error: null }))
    fetcher()
      .then((data) => !cancelled && setState({ data, loading: false, error: null }))
      .catch(
        (e) => !cancelled && setState({ data: null, loading: false, error: getErrorMessage(e, 'Không tải được dữ liệu') }),
      )
    return () => {
      cancelled = true
    }
  }, [fetcher])
  useEffect(() => load(), [load])
  return { ...state, reload: load }
}

/** Khung một khối biểu đồ với loading / lỗi / rỗng. */
function ChartCard({ title, block, children }) {
  const { data, loading, error, reload } = block
  let body
  if (loading) body = <Skeleton active paragraph={{ rows: 5 }} />
  else if (error)
    body = (
      <Alert
        type="error"
        showIcon
        message={error}
        action={
          <Button size="small" onClick={reload}>
            Thử lại
          </Button>
        }
      />
    )
  else if (!Array.isArray(data) || data.length === 0 || data.every((d) => !d.count))
    body = <Empty description="Chưa có dữ liệu" />
  else body = children(data)
  return (
    <Card title={title} style={{ height: '100%' }}>
      {body}
    </Card>
  )
}

const loansByMonth = () => fetchLoansByMonth(12)
const topBooks = () => fetchTopBooks(10)

export default function DashboardTab() {
  const summary = useBlock(fetchDashboardSummary)
  const months = useBlock(loansByMonth)
  const top = useBlock(topBooks)
  const share = useBlock(fetchCategoryShare)
  const s = summary.data

  const cards = [
    { key: 'titles', title: 'Tổng đầu sách', value: s?.totalTitles },
    { key: 'copies', title: 'Tổng bản sao', value: s?.totalCopies },
    { key: 'active', title: 'Đang mượn', value: s?.activeLoans },
    { key: 'overdue', title: 'Quá hạn', value: s?.overdueLoans, color: '#cf1322' },
    { key: 'readers', title: 'Độc giả hoạt động', value: s?.activeReaders },
    { key: 'fines', title: 'Tiền phạt chưa thu', value: s?.unpaidFinesTotal, money: true },
  ]

  return (
    <div>
      {summary.error && (
        <Alert
          type="error"
          showIcon
          message={summary.error}
          style={{ marginBottom: 16 }}
          action={
            <Button size="small" onClick={summary.reload}>
              Thử lại
            </Button>
          }
        />
      )}
      <Row gutter={[16, 16]} style={{ marginBottom: 16 }}>
        {cards.map((c) => (
          <Col key={c.key} xs={12} md={8} xl={4}>
            <Card>
              <Statistic
                title={c.title}
                loading={summary.loading}
                value={s ? c.value : '—'}
                formatter={c.money && s ? (v) => formatMoney(v) : undefined}
                styles={c.color ? { content: { color: c.color } } : undefined}
              />
            </Card>
          </Col>
        ))}
      </Row>
      <Row gutter={[16, 16]}>
        <Col xs={24} xl={14}>
          <ChartCard title="Lượt mượn 12 tháng gần nhất" block={months}>
            {(data) => (
              <div style={{ width: '100%', height: 300 }} aria-label="Biểu đồ lượt mượn theo tháng">
                <ResponsiveContainer>
                  <BarChart data={data.map((d) => ({ ...d, label: formatMonth(d.month) }))}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} />
                    <XAxis dataKey="label" />
                    <YAxis allowDecimals={false} />
                    <Tooltip formatter={(v) => [v, 'Lượt mượn']} />
                    <Bar dataKey="count" name="Lượt mượn" fill={PRIMARY} radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </ChartCard>
        </Col>
        <Col xs={24} xl={10}>
          <ChartCard title="Tỷ lệ mượn theo thể loại" block={share}>
            {(data) => (
              <div style={{ width: '100%', height: 300 }} aria-label="Biểu đồ tỷ lệ theo thể loại">
                <ResponsiveContainer>
                  <PieChart>
                    <Pie data={data} dataKey="count" nameKey="category" innerRadius="50%" outerRadius="80%" paddingAngle={2}>
                      {data.map((d, i) => (
                        <Cell key={d.category} fill={COLORS[i % COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip formatter={(v, name) => [v, name]} />
                    <Legend verticalAlign="bottom" />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            )}
          </ChartCard>
        </Col>
        <Col xs={24}>
          <ChartCard title="Top 10 sách được mượn nhiều nhất" block={top}>
            {(data) => (
              <div style={{ width: '100%', height: Math.max(240, data.length * 36) }} aria-label="Biểu đồ top sách">
                <ResponsiveContainer>
                  <BarChart data={data} layout="vertical" margin={{ left: 16 }}>
                    <CartesianGrid strokeDasharray="3 3" horizontal={false} />
                    <XAxis type="number" allowDecimals={false} />
                    <YAxis
                      type="category"
                      dataKey="title"
                      width={180}
                      tickFormatter={(t) => (t.length > 26 ? `${t.slice(0, 25)}…` : t)}
                    />
                    <Tooltip formatter={(v) => [v, 'Lượt mượn']} />
                    <Bar dataKey="count" name="Lượt mượn" fill={SECONDARY} radius={[0, 4, 4, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </ChartCard>
        </Col>
      </Row>
    </div>
  )
}
