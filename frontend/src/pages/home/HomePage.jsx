import { Input, Typography } from 'antd'
import { useNavigate } from 'react-router-dom'
import { fetchBooks } from '../../api/books.js'
import { fetchRecommendations } from '../../api/me.js'
import { useAuth } from '../../auth/useAuth.js'
import PageState from '../../components/PageState.jsx'
import { useAsync } from '../../hooks/useAsync.js'
import BookGrid from '../public/BookGrid.jsx'

export default function HomePage() {
  const navigate = useNavigate()
  const { authenticated } = useAuth()
  const {
    data: books,
    loading,
    error,
    reload,
  } = useAsync(() => fetchBooks({ page: 0, size: 8, sort: 'createdAt,desc' }).then((p) => p.content ?? []), [], {
    initialData: [],
    errorMessage: 'Không tải được danh sách sách mới',
  })

  // Gợi ý cho bạn: chỉ khi đăng nhập; lỗi hoặc rỗng thì ẩn khối.
  const { data: recommended } = useAsync(
    () => fetchRecommendations(8).then((list) => (Array.isArray(list) ? list : [])).catch(() => []),
    [],
    { initialData: [], enabled: authenticated },
  )

  const search = (value) => {
    const keyword = value.trim()
    navigate(keyword ? `/tra-cuu?keyword=${encodeURIComponent(keyword)}` : '/tra-cuu')
  }

  return (
    <div>
      <Typography.Title level={3}>Trang chủ</Typography.Title>
      <Typography.Paragraph type="secondary">
        Chào mừng đến hệ thống thư viện phân quyền theo vai trò (Quản trị viên, Thủ thư, Độc giả).
      </Typography.Paragraph>
      <Input.Search
        size="large"
        enterButton="Tìm sách"
        placeholder="Tìm theo tên sách, tác giả, ISBN"
        style={{ maxWidth: 560, marginBottom: 32 }}
        onSearch={search}
      />
      {authenticated && recommended.length > 0 && (
        <section style={{ marginBottom: 32 }}>
          <Typography.Title level={4}>Gợi ý cho bạn</Typography.Title>
          <BookGrid books={recommended} />
        </section>
      )}
      <Typography.Title level={4}>Sách mới</Typography.Title>
      <PageState
        loading={loading}
        error={error}
        empty={books.length === 0}
        emptyText="Chưa có sách nào trong thư viện"
        onRetry={reload}
        variant="spin"
      >
        <BookGrid books={books} />
      </PageState>
    </div>
  )
}
