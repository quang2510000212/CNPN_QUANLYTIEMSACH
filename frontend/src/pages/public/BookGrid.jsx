import { Col, Row } from 'antd'
import BookCard from './BookCard.jsx'

export default function BookGrid({ books }) {
  return (
    <Row gutter={[16, 16]}>
      {books.map((b) => (
        <Col key={b.id} xs={12} sm={8} md={6} xl={4}>
          <BookCard book={b} />
        </Col>
      ))}
    </Row>
  )
}
