import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as api from '../../api/catalog.js'
import CatalogPage from './CatalogPage.jsx'

vi.mock('../../api/catalog.js')

const categories = [
  { id: 1, name: 'Văn học', description: 'Tiểu thuyết, truyện ngắn' },
  { id: 2, name: 'Khoa học', description: '' },
]

beforeEach(() => {
  vi.resetAllMocks()
  api.fetchCatalog.mockImplementation(async (resource) =>
    resource === 'categories' ? categories : [{ id: 9, name: 'Nguyễn Nhật Ánh', description: '' }],
  )
})

describe('CatalogPage', () => {
  it('hiển thị tab thể loại và nạp danh sách', async () => {
    render(<CatalogPage />)
    expect(await screen.findByText('Văn học')).toBeInTheDocument()
    expect(api.fetchCatalog).toHaveBeenCalledWith('categories')
    expect(screen.getByRole('tab', { name: 'Tác giả' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Nhà xuất bản' })).toBeInTheDocument()
  })

  it('chuyển sang tab tác giả gọi đúng resource', async () => {
    const user = userEvent.setup()
    render(<CatalogPage />)
    await screen.findByText('Văn học')
    await user.click(screen.getByRole('tab', { name: 'Tác giả' }))
    expect(await screen.findByText('Nguyễn Nhật Ánh')).toBeInTheDocument()
    expect(api.fetchCatalog).toHaveBeenCalledWith('authors')
  })

  it('hiện thông báo lỗi và nút thử lại khi tải thất bại', async () => {
    api.fetchCatalog.mockRejectedValue({ response: { data: { message: 'Lỗi máy chủ' } } })
    render(<CatalogPage />)
    expect(await screen.findByText('Lỗi máy chủ')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Thử lại' })).toBeInTheDocument()
  })

  it('thêm thể loại gọi API với tên và mô tả', async () => {
    const user = userEvent.setup()
    api.createCatalogItem.mockResolvedValue({ id: 3, name: 'Lịch sử', description: 'Sử học' })
    render(<CatalogPage />)
    await screen.findByText('Văn học')
    await user.click(screen.getByRole('button', { name: /Thêm thể loại/ }))
    await user.type(await screen.findByLabelText('Tên'), 'Lịch sử')
    await user.type(screen.getByLabelText('Mô tả'), 'Sử học')
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    await waitFor(() =>
      expect(api.createCatalogItem).toHaveBeenCalledWith('categories', {
        name: 'Lịch sử',
        description: 'Sử học',
      }),
    )
  })

  it('hiện lỗi validate từ fieldErrors lên ô Tên', async () => {
    const user = userEvent.setup()
    api.createCatalogItem.mockRejectedValue({
      response: {
        status: 409,
        data: { message: 'Thể loại đã tồn tại', fieldErrors: [{ field: 'name', message: 'Tên đã tồn tại' }] },
      },
    })
    render(<CatalogPage />)
    await screen.findByText('Văn học')
    await user.click(screen.getByRole('button', { name: /Thêm thể loại/ }))
    await user.type(await screen.findByLabelText('Tên'), 'Văn học')
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    expect(await screen.findByText('Tên đã tồn tại')).toBeInTheDocument()
  })

  it('sửa thể loại gọi PUT với id', async () => {
    const user = userEvent.setup()
    api.updateCatalogItem.mockResolvedValue({})
    render(<CatalogPage />)
    await screen.findByText('Khoa học')
    await user.click(screen.getAllByRole('button', { name: /Sửa/ })[1])
    const input = await screen.findByLabelText('Tên')
    expect(input).toHaveValue('Khoa học')
    await user.clear(input)
    await user.type(input, 'Khoa học tự nhiên')
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    await waitFor(() =>
      expect(api.updateCatalogItem).toHaveBeenCalledWith('categories', 2, {
        name: 'Khoa học tự nhiên',
        description: '',
      }),
    )
  })

  it('xóa qua Popconfirm gọi API', async () => {
    const user = userEvent.setup()
    api.deleteCatalogItem.mockResolvedValue()
    render(<CatalogPage />)
    await screen.findByText('Văn học')
    await user.click(screen.getAllByRole('button', { name: /Xóa/ })[0])
    await user.click(await screen.findByRole('button', { name: 'Xóa', exact: true }))
    await waitFor(() => expect(api.deleteCatalogItem).toHaveBeenCalledWith('categories', 1))
  })

  it('xóa bị 409 hiện thông báo đang được sách sử dụng', async () => {
    const user = userEvent.setup()
    api.deleteCatalogItem.mockRejectedValue({ response: { status: 409, data: { message: 'x' } } })
    render(<CatalogPage />)
    await screen.findByText('Văn học')
    await user.click(screen.getAllByRole('button', { name: /Xóa/ })[0])
    await user.click(await screen.findByRole('button', { name: 'Xóa', exact: true }))
    expect(await screen.findByText(/đang được sách sử dụng/)).toBeInTheDocument()
  })
})
