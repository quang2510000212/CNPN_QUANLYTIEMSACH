import { useEffect, useState } from 'react'
import { Alert, Input, Spin, Typography } from 'antd'
import { useNavigate } from 'react-router-dom'
import { fetchBooks } from '../../api/books.js'
import { getErrorMessage } from '../../api/errors.js'
import BookGrid from '../public/BookGrid.jsx'

export default function HomePage() {
  const navigate = useNavigate()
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
      <Typography.Title level={4}>Sách mới</Typography.Title>
      {error && <Alert type="error" showIcon message={error} />}
      <Spin spinning={loading}>
        <BookGrid books={books} />
      </Spin>
    </div>
  )
}
