import { useEffect, useState } from 'react'
import { Alert, Input, Spin, Typography } from 'antd'
import { useNavigate } from 'react-router-dom'
import { fetchBooks } from '../../api/books.js'
import { getErrorMessage } from '../../api/errors.js'
import { fetchRecommendations } from '../../api/me.js'
import { useAuth } from '../../auth/useAuth.js'
import BookGrid from '../public/BookGrid.jsx'

export default function HomePage() {
  const navigate = useNavigate()
  const { authenticated } = useAuth()
  const [recommended, setRecommended] = useState([])
  const [books, setBooks] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    let cancelled = false
    fetchBooks({ page: 0, size: 8, sort: 'createdAt,desc' })
      .then((p) => !cancelled && setBooks(p.content ?? []))
      .catch((e) => !cancelled && setError(getErrorMessage(e, 'Không tải được danh sách sách mới')))
      .finally(() => !cancelled && setLoading(false))
    return () => {
      cancelled = true
    }
  }, [])

  // Gợi ý cho bạn: chỉ khi đăng nhập; lỗi hoặc rỗng thì ẩn khối.
  useEffect(() => {
    if (!authenticated) return undefined
    let cancelled = false
    fetchRecommendations(8)
      .then((list) => !cancelled && setRecommended(Array.isArray(list) ? list : []))
      .catch(() => !cancelled && setRecommended([]))
    return () => {
      cancelled = true
    }
  }, [authenticated])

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
      {error && <Alert type="error" showIcon message={error} />}
      <Spin spinning={loading}>
        <BookGrid books={books} />
      </Spin>
    </div>
  )
}
