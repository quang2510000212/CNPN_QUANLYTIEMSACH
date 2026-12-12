import { Col, Row } from 'antd'
import BookCard from './BookCard.jsx'

/** compact: lưới thẻ nhỏ (dùng cho "Sách tương tự"). */
export default function BookGrid({ books, compact = false }) {
  return (
    <Row gutter={[16, 16]}>
      {books.map((b) => (
        <Col key={b.id} xs={12} sm={8} md={6} xl={4}>
          <BookCard book={b} compact={compact} />
        </Col>
      ))}
    </Row>
  )
}
