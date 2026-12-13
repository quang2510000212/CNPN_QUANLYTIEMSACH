import { useEffect, useState } from 'react'
import { Badge, Button, Empty, List, Popover, Spin, Typography, message } from 'antd'
import {
  BellOutlined,
  ClockCircleOutlined,
  ExclamationCircleOutlined,
  InfoCircleOutlined,
  ReadOutlined,
} from '@ant-design/icons'
import {
  fetchNotifications,
  fetchUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
} from '../api/notifications.js'
import { getErrorMessage } from '../api/errors.js'
import { useAsync } from '../hooks/useAsync.js'
import { ErrorAlert } from '../components/PageState.jsx'
import { POLL_INTERVAL_MS, timeAgo } from './notificationUtils.js'

const TYPE_ICONS = {
  DUE_SOON: <ClockCircleOutlined style={{ color: '#fa8c16' }} />,
  OVERDUE: <ExclamationCircleOutlined style={{ color: '#cf1322' }} />,
  RESERVATION_READY: <ReadOutlined style={{ color: '#52c41a' }} />,
  SYSTEM: <InfoCircleOutlined style={{ color: '#1677ff' }} />,
}

/** Chuông thông báo trên header: số chưa đọc (poll 60 giây) và danh sách 10 thông báo mới nhất. */
export default function NotificationBell() {
  const [open, setOpen] = useState(false)
  const unread = useAsync(() => fetchUnreadCount().then((d) => d?.count ?? 0), [], { initialData: 0 })
  const count = unread.data ?? 0
  const { setData: setCount, reload: refreshCount } = unread
  const list = useAsync(() => fetchNotifications({ page: 0, size: 10 }).then((p) => p?.content ?? []), [], {
    initialData: [],
    errorMessage: 'Không tải được thông báo',
    enabled: open,
  })
  const { data: items, loading, error, setData: setItems } = list

  // Poll mỗi 60 giây, tạm dừng khi tab ẩn, cập nhật ngay khi tab hiện lại (lần đầu do useAsync tải).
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
    if (!document.hidden) start()
    document.addEventListener('visibilitychange', onVisibility)
    return () => {
      stop()
      document.removeEventListener('visibilitychange', onVisibility)
    }
  }, [refreshCount])

  const onOpenChange = (next) => {
    setOpen(next)
    if (next) refreshCount()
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
    <div style={{ width: 340, maxWidth: 'calc(100vw - 64px)' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
        <Typography.Text strong>Thông báo</Typography.Text>
        <Button type="link" size="small" disabled={count === 0} onClick={readAll}>
          Đánh dấu tất cả đã đọc
        </Button>
      </div>
      <ErrorAlert message={error} onRetry={list.reload} style={{ marginBottom: 8 }} />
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
