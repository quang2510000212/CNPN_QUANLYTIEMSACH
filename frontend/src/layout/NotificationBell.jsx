import { useCallback, useEffect, useState } from 'react'
import { Alert, Badge, Button, Empty, List, Popover, Spin, Typography, message } from 'antd'
import {
  BellOutlined,
  ClockCircleOutlined,
  ExclamationCircleOutlined,
  InfoCircleOutlined,
  ReadOutlined,
} from '@ant-design/icons'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/vi'
import {
  fetchNotifications,
  fetchUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
} from '../api/notifications.js'
import { getErrorMessage } from '../api/errors.js'

dayjs.extend(relativeTime)

export const POLL_INTERVAL_MS = 60_000

const TYPE_ICONS = {
  DUE_SOON: <ClockCircleOutlined style={{ color: '#fa8c16' }} />,
  OVERDUE: <ExclamationCircleOutlined style={{ color: '#cf1322' }} />,
  RESERVATION_READY: <ReadOutlined style={{ color: '#52c41a' }} />,
  SYSTEM: <InfoCircleOutlined style={{ color: '#1677ff' }} />,
}

/** "2026-12-12T08:00:00Z" -> "2 giờ trước" */
export const timeAgo = (value) => (value ? dayjs(value).locale('vi').fromNow() : '')

/** Chuông thông báo trên header: số chưa đọc (poll 60 giây) và danh sách 10 thông báo mới nhất. */
export default function NotificationBell() {
  const [count, setCount] = useState(0)
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)

  const refreshCount = useCallback(async () => {
    try {
      const data = await fetchUnreadCount()
      setCount(data?.count ?? 0)
    } catch {
      // lỗi mạng khi poll: giữ số cũ, thử lại ở lượt sau
    }
  }, [])

  // Poll mỗi 60 giây, tạm dừng khi tab ẩn, cập nhật ngay khi tab hiện lại.
  useEffect(() => {
    let timer = null
    const stop = () => {
      if (timer) clearInterval(timer)
      timer = null
    }
    const start = () => {
      stop()
      timer = setInterval(refreshCount, POLL_INTERVAL_MS)
    }
    const onVisibility = () => {
      if (document.hidden) {
        stop()
      } else {
        refreshCount()
        start()
      }
    }
    refreshCount()
    if (!document.hidden) start()
    document.addEventListener('visibilitychange', onVisibility)
    return () => {
      stop()
      document.removeEventListener('visibilitychange', onVisibility)
    }
  }, [refreshCount])

  const loadList = useCallback(async () => {
    setLoading(true)
    try {
      const page = await fetchNotifications({ page: 0, size: 10 })
      setItems(page?.content ?? [])
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được thông báo'))
    } finally {
      setLoading(false)
    }
  }, [])

  const onOpenChange = (next) => {
    setOpen(next)
    if (next) {
      loadList()
      refreshCount()
    }
  }

  const read = async (item) => {
    if (item.read) return
    try {
      await markNotificationRead(item.id)
      setItems((list) => list.map((n) => (n.id === item.id ? { ...n, read: true } : n)))
      setCount((c) => Math.max(0, c - 1))
    } catch (e) {
      message.error(getErrorMessage(e, 'Không đánh dấu được đã đọc'))
    }
  }

  const readAll = async () => {
    try {
      await markAllNotificationsRead()
      setItems((list) => list.map((n) => ({ ...n, read: true })))
      setCount(0)
    } catch (e) {
      message.error(getErrorMessage(e, 'Không đánh dấu được đã đọc'))
    }
  }

  const content = (
    <div style={{ width: 340 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
        <Typography.Text strong>Thông báo</Typography.Text>
        <Button type="link" size="small" disabled={count === 0} onClick={readAll}>
          Đánh dấu tất cả đã đọc
        </Button>
      </div>
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 8 }} />}
      <Spin spinning={loading}>
        <List
          size="small"
          style={{ maxHeight: 400, overflowY: 'auto' }}
          locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có thông báo" /> }}
          dataSource={items}
          renderItem={(n) => (
            <List.Item
              role="button"
              tabIndex={0}
              aria-label={n.title}
              onClick={() => read(n)}
              onKeyDown={(e) => e.key === 'Enter' && read(n)}
              style={{ cursor: 'pointer', background: n.read ? undefined : '#e6f4ff' }}
            >
              <List.Item.Meta
                avatar={TYPE_ICONS[n.type] ?? TYPE_ICONS.SYSTEM}
                title={<span style={{ fontWeight: n.read ? 400 : 600 }}>{n.title}</span>}
                description={
                  <>
                    <div>{n.message}</div>
                    <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                      {timeAgo(n.createdAt)}
                    </Typography.Text>
                  </>
                }
              />
            </List.Item>
          )}
        />
      </Spin>
    </div>
  )

  return (
    <Popover content={content} trigger="click" placement="bottomRight" open={open} onOpenChange={onOpenChange}>
      <Badge count={count} overflowCount={99} size="small">
        <Button shape="circle" icon={<BellOutlined />} aria-label="Thông báo" />
      </Badge>
    </Popover>
  )
}
