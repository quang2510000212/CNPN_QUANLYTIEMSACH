import { Alert, Button, Empty, Result, Skeleton, Spin } from 'antd'

/** Alert lỗi gọn kèm nút "Thử lại" (dùng phía trên bảng/danh sách). */
export function ErrorAlert({ message, onRetry, style }) {
  if (!message) return null
  return (
    <Alert
      type="error"
      showIcon
      message={message}
      style={{ marginBottom: 16, ...style }}
      action={
        onRetry ? (
          <Button size="small" onClick={onRetry}>
            Thử lại
          </Button>
        ) : undefined
      }
    />
  )
}

/**
 * Khung trạng thái dùng chung cho một khối dữ liệu: đang tải / lỗi / rỗng / nội dung.
 *
 * - loading: true -> Skeleton (variant="skeleton", mặc định) hoặc Spin (variant="spin").
 * - error: chuỗi lỗi -> Alert (mặc định) hoặc Result lỗi (display="result") kèm nút "Thử lại" nếu có onRetry.
 * - empty: true -> Empty với emptyText.
 * - ngược lại hiển thị children.
 */
export default function PageState({
  loading = false,
  error = null,
  empty = false,
  onRetry,
  emptyText = 'Chưa có dữ liệu',
  variant = 'skeleton',
  display = 'alert',
  rows = 4,
  children,
}) {
  if (loading) {
    return variant === 'spin' ? (
      <div style={{ display: 'grid', placeItems: 'center', padding: 48 }} role="status" aria-label="Đang tải">
        <Spin size="large" />
      </div>
    ) : (
      <div role="status" aria-label="Đang tải">
        <Skeleton active paragraph={{ rows }} />
      </div>
    )
  }
  if (error) {
    if (display === 'result') {
      return (
        <Result
          status="error"
          title="Không tải được dữ liệu"
          subTitle={error}
          extra={
            onRetry ? (
              <Button type="primary" onClick={onRetry}>
                Thử lại
              </Button>
            ) : undefined
          }
        />
      )
    }
    return <ErrorAlert message={error} onRetry={onRetry} style={{ marginBottom: 0 }} />
  }
  if (empty) return <Empty description={emptyText} />
  return <>{children}</>
}
