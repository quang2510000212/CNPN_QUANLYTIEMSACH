import { Alert, Button, Checkbox, Empty, Input, InputNumber, Pagination, Select, Space, Spin, Typography } from 'antd'
import { useSearchParams } from 'react-router-dom'
import { fetchBooks } from '../../api/books.js'
import { fetchCatalog } from '../../api/catalog.js'
import { useAsync } from '../../hooks/useAsync.js'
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

  const keyword = params.get('keyword') ?? ''
  const categoryId = toInt(params.get('categoryId'))
  const authorId = toInt(params.get('authorId'))
  const yearFrom = toInt(params.get('yearFrom'))
  const yearTo = toInt(params.get('yearTo'))
  const available = params.get('available') === 'true'
  const page = Math.max(toInt(params.get('page')) ?? 1, 1) // trên URL đếm từ 1

  const { data: categories } = useAsync(() => fetchCatalog('categories').catch(() => []), [], { initialData: [] })
  const { data: authors } = useAsync(() => fetchCatalog('authors').catch(() => []), [], { initialData: [] })
  const { data, loading, error, reload: load } = useAsync(
    () =>
      fetchBooks({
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
    [keyword, categoryId, authorId, yearFrom, yearTo, available, page],
    { initialData: { content: [], totalElements: 0 }, errorMessage: 'Không tải được danh sách sách' },
  )

  /** Cập nhật tham số URL; đổi bộ lọc thì về trang 1. */
  const update = (patch, { keepPage = false } = {}) => {
    const next = new URLSearchParams(params)
    Object.entries(patch).forEach(([k, v]) => {
      if (v === undefined || v === null || v === '' || v === false) next.delete(k)
      else next.set(k, String(v))
    })
    if (!keepPage) next.delete('page')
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
            <Button size="small" onClick={load}>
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
