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
export default function BookCard({ book }) {
  return (
    <Link to={`/sach/${book.id}`} aria-label={book.title} style={{ display: 'block', height: '100%' }}>
      <Card
        hoverable
        style={{ height: '100%' }}
        cover={
          <div style={{ display: 'grid', placeItems: 'center', padding: 16, background: '#fafafa' }}>
            <BookCover book={book} width={140} height={196} />
          </div>
        }
      >
        <Typography.Paragraph strong ellipsis={{ rows: 2 }} style={{ marginBottom: 4, minHeight: 44 }}>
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
