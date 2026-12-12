import { useCallback, useEffect, useState } from 'react'
import {
  Alert,
  Button,
  Checkbox,
  Input,
  InputNumber,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Typography,
  message,
} from 'antd'
import { BarcodeOutlined, DeleteOutlined, EditOutlined, PlusOutlined, UploadOutlined } from '@ant-design/icons'
import { deleteBook, exportBooks, fetchBook, fetchBooks } from '../../api/books.js'
import { fetchCatalog } from '../../api/catalog.js'
import { getErrorMessage } from '../../api/errors.js'
import Can from '../../auth/Can.jsx'
import ExportExcelButton from '../../components/ExportExcelButton.jsx'
import BookCover from './BookCover.jsx'
import BookFormDrawer from './BookFormDrawer.jsx'
import CopiesDrawer from './CopiesDrawer.jsx'
import ImportBooksModal from './ImportBooksModal.jsx'

const PAGE_SIZE = 10
const EMPTY_FILTERS = {
  keyword: '',
  categoryId: undefined,
  authorId: undefined,
  publisherId: undefined,
  yearFrom: null,
  yearTo: null,
  available: false,
}
const toOptions = (list) => (list ?? []).map((i) => ({ value: i.id, label: i.name }))

export default function BooksPage() {
  const [options, setOptions] = useState({ categories: [], authors: [], publishers: [] })
  const [filters, setFilters] = useState(EMPTY_FILTERS)
  const [paging, setPaging] = useState({ page: 0, size: PAGE_SIZE })
  const [data, setData] = useState({ content: [], totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [drawer, setDrawer] = useState({ open: false, book: null })
  const [copiesBook, setCopiesBook] = useState(null)
  const [importOpen, setImportOpen] = useState(false)

  useEffect(() => {
    Promise.all([fetchCatalog('categories'), fetchCatalog('authors'), fetchCatalog('publishers')])
      .then(([categories, authors, publishers]) => setOptions({ categories, authors, publishers }))
      .catch(() => message.warning('Không tải được danh mục thể loại, tác giả, nhà xuất bản'))
  }, [])

  const filterParams = useCallback(
    () => ({
      keyword: filters.keyword || undefined,
      categoryId: filters.categoryId,
      authorId: filters.authorId,
      publisherId: filters.publisherId,
      yearFrom: filters.yearFrom ?? undefined,
      yearTo: filters.yearTo ?? undefined,
      available: filters.available ? true : undefined,
    }),
    [filters],
  )

  const load = useCallback(async () => {
    try {
      setData(
        await fetchBooks({
          ...filterParams(),
          page: paging.page,
          size: paging.size,
          sort: 'title,asc',
        }),
      )
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được danh sách sách'))
    } finally {
      setLoading(false)
    }
  }, [filterParams, paging])

  useEffect(() => {
    load()
  }, [load])

  const changeFilter = (patch) => {
    setLoading(true)
    setFilters((f) => ({ ...f, ...patch }))
    setPaging((p) => ({ ...p, page: 0 }))
  }

  const openEdit = async (book) => {
    try {
      const detail = await fetchBook(book.id) // BookDetail có mô tả và giá
      setDrawer({ open: true, book: { ...book, ...detail } })
    } catch (e) {
      message.error(getErrorMessage(e, 'Không tải được thông tin sách'))
    }
  }

  const remove = async (book) => {
    try {
      await deleteBook(book.id)
      message.success('Đã xóa đầu sách')
      load()
    } catch (e) {
      if (e?.response?.status === 409) {
        message.error('Không xóa được: sách còn bản sao đang được mượn')
      } else {
        message.error(getErrorMessage(e, 'Không xóa được đầu sách'))
      }
    }
  }

  const columns = [
    {
      title: 'Bìa',
      dataIndex: 'coverUrl',
      width: 70,
      render: (_, book) => <BookCover book={book} />,
    },
    { title: 'ISBN', dataIndex: 'isbn' },
    { title: 'Tên sách', dataIndex: 'title' },
    {
      title: 'Tác giả',
      dataIndex: 'authors',
      render: (authors) => (authors ?? []).map((a) => a.name).join(', '),
    },
    { title: 'Thể loại', dataIndex: ['category', 'name'] },
    { title: 'NXB', dataIndex: ['publisher', 'name'] },
    { title: 'Năm', dataIndex: 'publishYear', align: 'center' },
    {
      title: 'Còn/Tổng',
      key: 'copies',
      align: 'center',
      render: (_, b) => (
        <Tag color={b.availableCopies > 0 ? 'green' : 'red'}>
          {b.availableCopies}/{b.totalCopies}
        </Tag>
      ),
    },
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, book) => (
        <Space wrap>
          <Button size="small" icon={<BarcodeOutlined />} onClick={() => setCopiesBook(book)}>
            Bản sao
          </Button>
          <Can perm="BOOK_MANAGE">
            <Button size="small" icon={<EditOutlined />} onClick={() => openEdit(book)}>
              Sửa
            </Button>
            <Popconfirm
              title={`Xóa sách "${book.title}"?`}
              okText="Xóa"
              cancelText="Hủy"
              okButtonProps={{ danger: true }}
              onConfirm={() => remove(book)}
            >
              <Button size="small" danger icon={<DeleteOutlined />}>
                Xóa
              </Button>
            </Popconfirm>
          </Can>
        </Space>
      ),
    },
  ]

  return (
    <div>
      <Typography.Title level={3}>Quản lý sách</Typography.Title>
      <Space wrap style={{ marginBottom: 16 }}>
        <Input.Search
          allowClear
          placeholder="Tìm theo tên sách, tác giả, ISBN"
          style={{ width: 300 }}
          onSearch={(value) => changeFilter({ keyword: value.trim() })}
        />
        <Select
          allowClear
          showSearch={{ optionFilterProp: 'label' }}
          placeholder="Thể loại"
          style={{ width: 160 }}
          options={toOptions(options.categories)}
          value={filters.categoryId}
          onChange={(categoryId) => changeFilter({ categoryId })}
          aria-label="Lọc theo thể loại"
        />
        <Select
          allowClear
          showSearch={{ optionFilterProp: 'label' }}
          placeholder="Tác giả"
          style={{ width: 160 }}
          options={toOptions(options.authors)}
          value={filters.authorId}
          onChange={(authorId) => changeFilter({ authorId })}
          aria-label="Lọc theo tác giả"
        />
        <Select
          allowClear
          showSearch={{ optionFilterProp: 'label' }}
          placeholder="Nhà xuất bản"
          style={{ width: 160 }}
          options={toOptions(options.publishers)}
          value={filters.publisherId}
          onChange={(publisherId) => changeFilter({ publisherId })}
          aria-label="Lọc theo nhà xuất bản"
        />
        <InputNumber
          placeholder="Từ năm"
          min={1000}
          max={9999}
          precision={0}
          style={{ width: 110 }}
          value={filters.yearFrom}
          onChange={(yearFrom) => changeFilter({ yearFrom })}
          aria-label="Từ năm"
        />
        <InputNumber
          placeholder="Đến năm"
          min={1000}
          max={9999}
          precision={0}
          style={{ width: 110 }}
          value={filters.yearTo}
          onChange={(yearTo) => changeFilter({ yearTo })}
          aria-label="Đến năm"
        />
        <Checkbox checked={filters.available} onChange={(e) => changeFilter({ available: e.target.checked })}>
          Chỉ còn sách
        </Checkbox>
        <Can perm="BOOK_MANAGE">
          <Button type="primary" icon={<PlusOutlined />} onClick={() => setDrawer({ open: true, book: null })}>
            Thêm sách
          </Button>
        </Can>
        <Can perm="BOOK_IMPORT">
          <Button icon={<UploadOutlined />} onClick={() => setImportOpen(true)}>
            Import Excel
          </Button>
          <ExportExcelButton onExport={() => exportBooks(filterParams())} fallbackName="sach.xlsx" />
        </Can>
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
      <Table
        rowKey="id"
        columns={columns}
        dataSource={data.content}
        loading={loading}
        locale={{ emptyText: 'Không có sách phù hợp' }}
        scroll={{ x: 'max-content' }}
        pagination={{
          current: paging.page + 1,
          pageSize: paging.size,
          total: data.totalElements,
          showSizeChanger: true,
          showTotal: (total) => `Tổng ${total} đầu sách`,
        }}
        onChange={(p) => {
          setLoading(true)
          setPaging({ page: p.current - 1, size: p.pageSize })
        }}
      />
      <ImportBooksModal
        open={importOpen}
        onClose={() => setImportOpen(false)}
        onImported={() => {
          setLoading(true)
          load()
        }}
      />
      <CopiesDrawer book={copiesBook} onClose={() => setCopiesBook(null)} onChanged={load} />
      <BookFormDrawer
        open={drawer.open}
        book={drawer.book}
        options={options}
        onClose={() => setDrawer({ open: false, book: null })}
        onSaved={() => {
          setDrawer({ open: false, book: null })
          setLoading(true)
          load()
        }}
      />
    </div>
  )
}
