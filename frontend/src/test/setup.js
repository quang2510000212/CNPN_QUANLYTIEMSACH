import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { message, notification } from 'antd'
import { afterAll, afterEach, vi } from 'vitest'
import { setViewportWidth } from './viewport.js'

// antd (Table, Tabs, Modal...) dùng ResizeObserver, jsdom không có sẵn.
if (!window.ResizeObserver) {
  window.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
}

// message/notification của antd render ở root riêng (RTL không dọn): hủy và chờ một nhịp
// để tránh cập nhật React chạy sau khi jsdom đã bị gỡ (lỗi "window is not defined").
afterEach(async () => {
  cleanup()
  setViewportWidth(1280)
  vi.useRealTimers()
  message.destroy()
  notification.destroy()
  await new Promise((resolve) => setTimeout(resolve, 0))
})

// Chờ các timer/animation còn lại của antd (rc-motion, Select, DatePicker) chạy xong trước khi gỡ jsdom.
afterAll(async () => {
  await new Promise((resolve) => setTimeout(resolve, 100))
})
