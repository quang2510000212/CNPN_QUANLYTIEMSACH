import { Card, Tag, Typography } from 'antd'
import { Link } from 'react-router-dom'
import BookCover from '../books/BookCover.jsx'

export function AvailabilityTag({ book }) {
  return book.availableCopies > 0 ? (
    <Tag color="green">Còn {book.availableCopies} bản</Tag>
  ) : (
    <Tag color="red">Hết sách</Tag>
  )
}

/** Thẻ sách dạng lưới: ảnh bìa, tên, tác giả, tình trạng. */
export default function BookCard({ book, compact = false }) {
  return (
    <Link to={`/sach/${book.id}`} aria-label={book.title} style={{ display: 'block', height: '100%' }}>
      <Card
        hoverable
        style={{ height: '100%' }}
        size={compact ? 'small' : 'default'}
        cover={
          <div style={{ display: 'grid', placeItems: 'center', padding: compact ? 8 : 16, background: '#fafafa' }}>
            <BookCover book={book} width={compact ? 96 : 140} height={compact ? 134 : 196} />
          </div>
        }
      >
        <Typography.Paragraph strong ellipsis={{ rows: 2 }} style={{ marginBottom: 4, minHeight: compact ? 0 : 44 }}>
          {book.title}
        </Typography.Paragraph>
        <Typography.Paragraph type="secondary" ellipsis style={{ marginBottom: 8 }}>
          {(book.authors ?? []).map((a) => a.name).join(', ')}
        </Typography.Paragraph>
        <AvailabilityTag book={book} />
      </Card>
    </Link>
  )
}
