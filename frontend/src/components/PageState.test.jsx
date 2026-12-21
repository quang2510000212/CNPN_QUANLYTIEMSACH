import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import PageState, { ErrorAlert } from './PageState.jsx'

describe('PageState', () => {
  it('đang tải: hiện skeleton, ẩn nội dung', () => {
    render(
      <PageState loading>
        <p>Nội dung</p>
      </PageState>,
    )
    expect(screen.getByRole('status', { name: 'Đang tải' })).toBeInTheDocument()
    expect(screen.queryByText('Nội dung')).not.toBeInTheDocument()
  })

  it('variant spin hiện Spin', () => {
    const { container } = render(<PageState loading variant="spin" />)
    expect(container.querySelector('.ant-spin')).toBeInTheDocument()
  })

  it('lỗi: hiện thông báo và nút Thử lại gọi onRetry', async () => {
    const onRetry = vi.fn()
    render(
      <PageState error="Máy chủ lỗi" onRetry={onRetry}>
        <p>Nội dung</p>
      </PageState>,
    )
    expect(screen.getByText('Máy chủ lỗi')).toBeInTheDocument()
    expect(screen.queryByText('Nội dung')).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: /Thử lại/ }))
    expect(onRetry).toHaveBeenCalledTimes(1)
  })

  it('lỗi dạng Result có tiêu đề và nút Thử lại', async () => {
    const onRetry = vi.fn()
    render(<PageState error="Mất kết nối" display="result" onRetry={onRetry} />)
    expect(screen.getByText('Không tải được dữ liệu')).toBeInTheDocument()
    expect(screen.getByText('Mất kết nối')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: /Thử lại/ }))
    expect(onRetry).toHaveBeenCalled()
  })

  it('lỗi không có onRetry thì không có nút', () => {
    render(<PageState error="Lỗi" />)
    expect(screen.queryByRole('button', { name: /Thử lại/ })).not.toBeInTheDocument()
  })

  it('rỗng: hiện Empty với emptyText', () => {
    render(
      <PageState empty emptyText="Chưa có sách">
        <p>Nội dung</p>
      </PageState>,
    )
    expect(screen.getByText('Chưa có sách')).toBeInTheDocument()
    expect(screen.queryByText('Nội dung')).not.toBeInTheDocument()
  })

  it('bình thường: hiện children', () => {
    render(
      <PageState>
        <p>Nội dung</p>
      </PageState>,
    )
    expect(screen.getByText('Nội dung')).toBeInTheDocument()
  })

  it('loading ưu tiên hơn error và empty', () => {
    render(<PageState loading error="Lỗi" empty />)
    expect(screen.getByRole('status')).toBeInTheDocument()
    expect(screen.queryByText('Lỗi')).not.toBeInTheDocument()
  })
})

describe('ErrorAlert', () => {
  it('không có message thì không render', () => {
    const { container } = render(<ErrorAlert message={null} />)
    expect(container).toBeEmptyDOMElement()
  })
})
