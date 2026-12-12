import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Checkbox, Empty, Input, InputNumber, Pagination, Select, Space, Spin, Typography } from 'antd'
import { useSearchParams } from 'react-router-dom'
import { fetchBooks } from '../../api/books.js'
import { fetchCatalog } from '../../api/catalog.js'
import { getErrorMessage } from '../../api/errors.js'
import BookGrid from './BookGrid.jsx'

export const SEARCH_PAGE_SIZE = 12
const toOptions = (list) => (list ?? []).map((i) => ({ value: i.id, label: i.name }))
const toInt = (v) => {
  const n = Number.parseInt(v, 10)
  return Number.isFinite(n) ? n : undefined
}

/** Trang tra cứu công khai; bộ lọc và trang hiện tại nằm trên URL query. */
export default function SearchPage() {
  const [params, setParams] = useSearchParams()
  const [categories, setCategories] = useState([])
  const [authors, setAuthors] = useState([])
  const [data, setData] = useState({ content: [], totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  const keyword = params.get('keyword') ?? ''
  const categoryId = toInt(params.get('categoryId'))
  const authorId = toInt(params.get('authorId'))
  const yearFrom = toInt(params.get('yearFrom'))
  const yearTo = toInt(params.get('yearTo'))
  const available = params.get('available') === 'true'
  const page = Math.max(toInt(params.get('page')) ?? 1, 1) // trên URL đếm từ 1

  useEffect(() => {
    fetchCatalog('categories').then(setCategories).catch(() => {})
    fetchCatalog('authors').then(setAuthors).catch(() => {})
  }, [])

  const load = useCallback(async () => {
    try {
      setData(
        await fetchBooks({
          keyword: keyword || undefined,
          categoryId,
          authorId,
          yearFrom,
          yearTo,
          available: available ? true : undefined,
          page: page - 1,
          size: SEARCH_PAGE_SIZE,
          sort: 'title,asc',
        }),
      )
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được danh sách sách'))
    } finally {
      setLoading(false)
    }
  }, [keyword, categoryId, authorId, yearFrom, yearTo, available, page])

  useEffect(() => {
    load()
  }, [load])

  /** Cập nhật tham số URL; đổi bộ lọc thì về trang 1. */
  const update = (patch, { keepPage = false } = {}) => {
    const next = new URLSearchParams(params)
    Object.entries(patch).forEach(([k, v]) => {
      if (v === undefined || v === null || v === '' || v === false) next.delete(k)
      else next.set(k, String(v))
    })
    if (!keepPage) next.delete('page')
    setLoading(true)
    setParams(next)
  }

  return (
    <div>
      <Typography.Title level={3}>Tra cứu sách</Typography.Title>
      <Space wrap style={{ marginBottom: 16 }}>
        <Input.Search
          key={keyword}
          allowClear
          defaultValue={keyword}
          placeholder="Tìm theo tên sách, tác giả, ISBN"
          style={{ width: 320 }}
          onSearch={(value) => update({ keyword: value.trim() })}
        />
        <Select
          allowClear
          showSearch={{ optionFilterProp: 'label' }}
          placeholder="Thể loại"
          style={{ width: 170 }}
          options={toOptions(categories)}
          value={categoryId}
          onChange={(v) => update({ categoryId: v })}
          aria-label="Lọc theo thể loại"
        />
        <Select
          allowClear
          showSearch={{ optionFilterProp: 'label' }}
          placeholder="Tác giả"
          style={{ width: 170 }}
          options={toOptions(authors)}
          value={authorId}
          onChange={(v) => update({ authorId: v })}
          aria-label="Lọc theo tác giả"
        />
        <InputNumber
          placeholder="Từ năm"
          min={1000}
          max={9999}
          precision={0}
          style={{ width: 110 }}
          value={yearFrom}
          onChange={(v) => update({ yearFrom: v })}
          aria-label="Từ năm"
        />
        <InputNumber
          placeholder="Đến năm"
          min={1000}
          max={9999}
          precision={0}
          style={{ width: 110 }}
          value={yearTo}
          onChange={(v) => update({ yearTo: v })}
          aria-label="Đến năm"
        />
        <Checkbox checked={available} onChange={(e) => update({ available: e.target.checked })}>
          Chỉ còn sách
        </Checkbox>
      </Space>
      {error && (
        <Alert
          type="error"
          showIcon
          message={error}
          style={{ marginBottom: 16 }}
          action={
            <Button
              size="small"
              onClick={() => {
                setLoading(true)
                load()
              }}
            >
              Thử lại
            </Button>
          }
        />
      )}
      <Spin spinning={loading}>
        {data.content.length > 0 ? (
          <BookGrid books={data.content} />
        ) : (
          !loading && !error && <Empty description="Không tìm thấy sách phù hợp" />
        )}
      </Spin>
      {data.totalElements > 0 && (
        <Pagination
          style={{ marginTop: 24, textAlign: 'center' }}
          align="center"
          current={page}
          pageSize={SEARCH_PAGE_SIZE}
          total={data.totalElements}
          showSizeChanger={false}
          showTotal={(total) => `Tổng ${total} đầu sách`}
          onChange={(p) => update({ page: p === 1 ? undefined : p }, { keepPage: true })}
        />
      )}
    </div>
  )
}
