import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { cloneElement } from 'react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as dash from '../../api/dashboard.js'
import ReportsPage from './ReportsPage.jsx'
import { formatMonth } from '../../utils/format.js'

vi.mock('../../api/dashboard.js')
// jsdom không có layout: cho ResponsiveContainer kích thước cố định.
vi.mock('recharts', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    ...actual,
    ResponsiveContainer: ({ children }) => <div>{cloneElement(children, { width: 600, height: 300 })}</div>,
  }
})

const summary = {
  totalTitles: 120, totalCopies: 480, activeLoans: 33, overdueLoans: 5, activeReaders: 77, unpaidFinesTotal: 150000,
}

beforeEach(() => {
  vi.resetAllMocks()
  dash.fetchDashboardSummary.mockResolvedValue(summary)
  dash.fetchLoansByMonth.mockResolvedValue([
    { month: '2026-01', count: 10 },
    { month: '2026-02', count: 14 },
  ])
  dash.fetchTopBooks.mockResolvedValue([{ bookId: 1, title: 'Clean Code', count: 9 }])
  dash.fetchCategoryShare.mockResolvedValue([
    { category: 'Văn học', count: 6 },
    { category: 'Công nghệ', count: 4 },
  ])
})

describe('Dashboard (KAN-130)', () => {
  it('hiện 6 thẻ thống kê, tiền phạt định dạng VND', async () => {
    render(<ReportsPage />)
    expect(await screen.findByText('120')).toBeInTheDocument()
    for (const t of ['Tổng đầu sách', 'Tổng bản sao', 'Đang mượn', 'Quá hạn', 'Độc giả hoạt động', 'Tiền phạt chưa thu']) {
      expect(screen.getByText(t)).toBeInTheDocument()
    }
    expect(screen.getByText('480')).toBeInTheDocument()
    expect(screen.getByText('150.000 đ')).toBeInTheDocument()
    expect(dash.fetchLoansByMonth).toHaveBeenCalledWith(12)
    expect(dash.fetchTopBooks).toHaveBeenCalledWith(10)
  })

  it('vẽ biểu đồ với nhãn tháng và chú thích thể loại', async () => {
    render(<ReportsPage />)
    expect(await screen.findByText('01/2026')).toBeInTheDocument()
    expect(screen.getByText('02/2026')).toBeInTheDocument()
    expect((await screen.findAllByText('Clean Code')).length).toBeGreaterThan(0)
    expect(await screen.findByText('Văn học')).toBeInTheDocument()
    expect(screen.getByText('Công nghệ')).toBeInTheDocument()
  })

  it('mỗi khối có lỗi/rỗng riêng và thử lại được', async () => {
    dash.fetchTopBooks.mockRejectedValueOnce({ response: { data: { message: 'Lỗi top sách' } } })
    dash.fetchCategoryShare.mockResolvedValue([])
    const user = userEvent.setup()
    render(<ReportsPage />)
    expect(await screen.findByText('Lỗi top sách')).toBeInTheDocument()
    expect(await screen.findByText('Chưa có dữ liệu')).toBeInTheDocument() // khối thể loại rỗng
    expect(await screen.findByText('01/2026')).toBeInTheDocument() // khối khác vẫn hiển thị
    await user.click(screen.getByRole('button', { name: 'Thử lại' }))
    expect((await screen.findAllByText('Clean Code')).length).toBeGreaterThan(0)
    await waitFor(() => expect(dash.fetchTopBooks).toHaveBeenCalledTimes(2))
  })

  it('formatMonth đổi 2026-01 thành 01/2026', () => {
    expect(formatMonth('2026-01')).toBe('01/2026')
  })
})
