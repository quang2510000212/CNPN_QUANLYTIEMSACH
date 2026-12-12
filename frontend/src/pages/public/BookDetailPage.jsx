import { useEffect, useState } from 'react'
import { Alert, Button, Descriptions, Result, Space, Spin, Typography, message } from 'antd'
import { useNavigate, useParams } from 'react-router-dom'
import { fetchBook, fetchSimilarBooks } from '../../api/books.js'
import { getErrorMessage } from '../../api/errors.js'
import { createReservation } from '../../api/reservations.js'
import Can from '../../auth/Can.jsx'
import BookCover from '../books/BookCover.jsx'
import { NotFoundPage } from '../pages.jsx'
import BookGrid from './BookGrid.jsx'
import { AvailabilityTag } from './BookCard.jsx'

const formatPrice = (price) => (price == null ? '' : `${Number(price).toLocaleString('vi-VN')} ₫`)

function BookDetail({ id }) {
  const navigate = useNavigate()
  const [book, setBook] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null) // { status, message }
  const [similar, setSimilar] = useState([])
  const [reserving, setReserving] = useState(false)
  const [reserved, setReserved] = useState(false)

  useEffect(() => {
    let cancelled = false
    fetchBook(id)
      .then((b) => !cancelled && setBook(b))
      .catch(
        (e) =>
          !cancelled &&
          setError({ status: e?.response?.status, message: getErrorMessage(e, 'Không tải được thông tin sách') }),
      )
      .finally(() => !cancelled && setLoading(false))
    // Lỗi sách tương tự thì chỉ ẩn mục này.
    fetchSimilarBooks(id, 6)
      .then((list) => !cancelled && setSimilar(Array.isArray(list) ? list : []))
      .catch(() => !cancelled && setSimilar([]))
    return () => {
      cancelled = true
    }
  }, [id])

  const reserve = async () => {
    setReserving(true)
    try {
      await createReservation(book.id)
      setReserved(true)
      message.success('Đã đặt trước sách. Thư viện sẽ thông báo khi sách sẵn sàng.')
    } catch (e) {
      message.error(getErrorMessage(e, 'Không đặt trước được sách'))
    } finally {
      setReserving(false)
    }
  }

  if (loading) {
    return (
      <div style={{ display: 'grid', placeItems: 'center', padding: 48 }}>
        <Spin size="large" />
      </div>
    )
  }
  if (error?.status === 404) return <NotFoundPage />
  if (error) return <Alert type="error" showIcon message={error.message} />

  return (
    <div>
      <Button type="link" onClick={() => navigate(-1)} style={{ paddingLeft: 0 }}>
        Quay lại
      </Button>
      <div style={{ display: 'flex', gap: 32, flexWrap: 'wrap' }}>
        <BookCover book={book} width={240} height={336} preview />
        <div style={{ flex: 1, minWidth: 280 }}>
          <Typography.Title level={2} style={{ marginTop: 0 }}>
            {book.title}
          </Typography.Title>
          <Descriptions column={1} size="small">
            <Descriptions.Item label="Tác giả">{(book.authors ?? []).map((a) => a.name).join(', ')}</Descriptions.Item>
            <Descriptions.Item label="Thể loại">{book.category?.name}</Descriptions.Item>
            <Descriptions.Item label="Nhà xuất bản">{book.publisher?.name}</Descriptions.Item>
            <Descriptions.Item label="Năm xuất bản">{book.publishYear}</Descriptions.Item>
            <Descriptions.Item label="ISBN">{book.isbn}</Descriptions.Item>
            {book.price != null && <Descriptions.Item label="Giá">{formatPrice(book.price)}</Descriptions.Item>}
            <Descriptions.Item label="Tình trạng">
              <Space>
                <AvailabilityTag book={book} />
                <span>
                  {book.availableCopies}/{book.totalCopies} bản sẵn sàng
                </span>
              </Space>
            </Descriptions.Item>
          </Descriptions>
          {book.availableCopies === 0 && (
            <Can perm="RESERVATION_OWN">
              <Button type="primary" loading={reserving} disabled={reserved} onClick={reserve}>
                {reserved ? 'Đã đặt trước' : 'Đặt trước'}
              </Button>
            </Can>
          )}
          {book.description && (
            <>
              <Typography.Title level={4}>Mô tả</Typography.Title>
              <Typography.Paragraph style={{ whiteSpace: 'pre-line' }}>{book.description}</Typography.Paragraph>
            </>
          )}
        </div>
      </div>
      {similar.length > 0 && (
        <section style={{ marginTop: 32 }}>
          <Typography.Title level={4}>Sách tương tự</Typography.Title>
          <BookGrid books={similar} compact />
        </section>
      )}
    </div>
  )
}

/** Chi tiết sách công khai. `:id` phải là số, ngược lại hiện 404. */
export default function BookDetailPage() {
  const { id } = useParams()
  if (!/^\d+$/.test(id)) return <NotFoundPage />
  return <BookDetail key={id} id={id} />
}
