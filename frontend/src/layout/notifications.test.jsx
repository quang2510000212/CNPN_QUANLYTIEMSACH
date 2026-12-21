import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import dayjs from 'dayjs'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import * as api from '../api/notifications.js'
import { AuthContext, defaultAuthValue } from '../auth/AuthContext.js'
import HeaderAuth from './HeaderAuth.jsx'
import NotificationBell from './NotificationBell.jsx'
import { POLL_INTERVAL_MS, timeAgo } from './notificationUtils.js'

vi.mock('../api/notifications.js')

const list = (read2 = false) => ({
  content: [
    { id: 1, type: 'OVERDUE', title: 'Sách quá hạn', message: 'Clean Code đã quá hạn', read: false, createdAt: dayjs().subtract(2, 'hour').toISOString() },
    { id: 2, type: 'DUE_SOON', title: 'Sắp đến hạn', message: 'Dune còn 2 ngày', read: read2, createdAt: dayjs().subtract(1, 'day').toISOString() },
  ],
  page: 0, size: 10, totalElements: 2, totalPages: 1,
})

beforeEach(() => {
  vi.resetAllMocks()
  api.fetchUnreadCount.mockResolvedValue({ count: 2 })
  api.fetchNotifications.mockResolvedValue(list())
  api.markNotificationRead.mockResolvedValue({})
  api.markAllNotificationsRead.mockResolvedValue({})
})
afterEach(() => vi.useRealTimers())

describe('NotificationBell (KAN-136)', () => {
  it('timeAgo hiện tiếng Việt', () => {
    expect(timeAgo(dayjs().subtract(2, 'hour').toISOString())).toBe('2 giờ trước')
  })

  it('hiện số chưa đọc, mở danh sách 10 thông báo, bấm để đánh dấu đã đọc', async () => {
    const user = userEvent.setup()
    render(<NotificationBell />)
    expect(await screen.findByText('2', { selector: '.ant-scroll-number-only-unit' })).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Thông báo' }))
    expect(await screen.findByText('Sách quá hạn')).toBeInTheDocument()
    expect(api.fetchNotifications).toHaveBeenCalledWith({ page: 0, size: 10 })
    expect(screen.getByText('2 giờ trước')).toBeInTheDocument()
    expect(screen.getByText('Clean Code đã quá hạn')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Sách quá hạn' }))
    await waitFor(() => expect(api.markNotificationRead).toHaveBeenCalledWith(1))
    await waitFor(() =>
      expect(screen.getByText('1', { selector: '.ant-scroll-number-only-unit' })).toBeInTheDocument(),
    )
  })

  it('Đánh dấu tất cả đã đọc gọi read-all và đưa số về 0', async () => {
    const user = userEvent.setup()
    render(<NotificationBell />)
    await user.click(screen.getByRole('button', { name: 'Thông báo' }))
    await screen.findByText('Sách quá hạn')
    await user.click(screen.getByRole('button', { name: 'Đánh dấu tất cả đã đọc' }))
    await waitFor(() => expect(api.markAllNotificationsRead).toHaveBeenCalled())
    await waitFor(() => expect(document.querySelector('.ant-badge-count')?.getAttribute('data-show') ?? 'false').toBe('false'))
  })

  it('poll 60 giây, dừng khi tab ẩn và khi unmount', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    const { unmount } = render(<NotificationBell />)
    await waitFor(() => expect(api.fetchUnreadCount).toHaveBeenCalledTimes(1))
    await act(async () => {
      await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS)
    })
    expect(api.fetchUnreadCount).toHaveBeenCalledTimes(2)

    Object.defineProperty(document, 'hidden', { value: true, configurable: true })
    act(() => {
      document.dispatchEvent(new Event('visibilitychange'))
    })
    await act(async () => {
      await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS * 2)
    })
    expect(api.fetchUnreadCount).toHaveBeenCalledTimes(2)

    Object.defineProperty(document, 'hidden', { value: false, configurable: true })
    act(() => {
      document.dispatchEvent(new Event('visibilitychange'))
    })
    expect(api.fetchUnreadCount).toHaveBeenCalledTimes(3)
    unmount()
    await act(async () => {
      await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS * 2)
    })
    expect(api.fetchUnreadCount).toHaveBeenCalledTimes(3)
  })

  it('chỉ hiện chuông trên header khi đã đăng nhập', async () => {
    const view = (authenticated) => (
      <AuthContext.Provider value={{ ...defaultAuthValue, ready: true, authenticated }}>
        <HeaderAuth />
      </AuthContext.Provider>
    )
    const { unmount } = render(view(false))
    expect(screen.queryByRole('button', { name: 'Thông báo' })).not.toBeInTheDocument()
    unmount()
    render(view(true))
    expect(screen.getByRole('button', { name: 'Thông báo' })).toBeInTheDocument()
  })
})
