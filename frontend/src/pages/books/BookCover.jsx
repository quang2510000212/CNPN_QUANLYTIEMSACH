import { Image } from 'antd'
import { BookOutlined } from '@ant-design/icons'
import { coverSrc } from '../../api/books.js'

/** Ảnh bìa; không có ảnh thì hiện khung giữ chỗ. */
export default function BookCover({ book, width = 40, height = 56, preview = false, style }) {
  const src = coverSrc(book?.coverUrl)
  if (!src) {
    return (
      <div
        aria-label="Chưa có ảnh bìa"
        style={{
          width,
          height,
          display: 'grid',
          placeItems: 'center',
          background: '#f0f0f0',
          color: '#bfbfbf',
          borderRadius: 4,
          fontSize: Math.min(width, height) / 2,
          ...style,
        }}
      >
        <BookOutlined />
      </div>
    )
  }
  return (
    <Image
      src={src}
      alt={book.title}
      width={width}
      height={height}
      preview={preview}
      style={{ objectFit: 'cover', borderRadius: 4, ...style }}
    />
  )
}
