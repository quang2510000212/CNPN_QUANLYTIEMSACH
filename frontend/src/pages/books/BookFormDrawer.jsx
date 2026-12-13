import { useState } from 'react'
import { Button, Col, Drawer, Form, Input, InputNumber, Row, Select, Space, Upload, message } from 'antd'
import { UploadOutlined } from '@ant-design/icons'
import { createBook, updateBook, uploadCover } from '../../api/books.js'
import { getErrorMessage, toFormFieldErrors } from '../../api/errors.js'
import BookCover from './BookCover.jsx'
import { validateCover } from './coverValidation.js'
import { useOverlayWidth } from '../../hooks/useResponsive.js'

const toOptions = (list) => (list ?? []).map((i) => ({ value: i.id, label: i.name }))

/**
 * Drawer thêm/sửa đầu sách. book = null: thêm mới; book = BookSummary: sửa.
 * options: { categories, authors, publishers } nạp từ API danh mục.
 */
export default function BookFormDrawer({ open, book, options, onClose, onSaved }) {
  const overlayWidth = useOverlayWidth(560)
  const [form] = Form.useForm()
  const [saving, setSaving] = useState(false)
  const [coverFile, setCoverFile] = useState(null)
  const isEdit = Boolean(book)

  // Mỗi lần mở Drawer: bỏ file ảnh bìa đã chọn lần trước (đặt lại state ngay trong lúc render, không dùng effect).
  const [wasOpen, setWasOpen] = useState(open)
  if (open !== wasOpen) {
    setWasOpen(open)
    if (open) setCoverFile(null)
  }
  const initialValues = book
    ? {
        isbn: book.isbn,
        title: book.title,
        authorIds: (book.authors ?? []).map((a) => a.id),
        categoryId: book.category?.id,
        publisherId: book.publisher?.id,
        publishYear: book.publishYear,
        price: book.price,
        description: book.description,
      }
    : undefined

  const beforeUpload = (file) => {
    const problem = validateCover(file)
    if (problem) {
      message.error(problem)
      return Upload.LIST_IGNORE
    }
    setCoverFile(file)
    return false // không upload ngay, gửi sau khi lưu đầu sách
  }

  const submit = async () => {
    let values
    try {
      values = await form.validateFields()
    } catch {
      return
    }
    const payload = {
      isbn: values.isbn.trim(),
      title: values.title.trim(),
      authorIds: values.authorIds,
      categoryId: values.categoryId,
      publisherId: values.publisherId,
      publishYear: values.publishYear,
      description: values.description ?? '',
      price: values.price ?? 0,
    }
    setSaving(true)
    let saved
    try {
      saved = isEdit ? await updateBook(book.id, payload) : await createBook(payload)
    } catch (e) {
      const fields = toFormFieldErrors(e)
      if (fields.length) form.setFields(fields)
      message.error(getErrorMessage(e))
      setSaving(false)
      return
    }
    if (coverFile) {
      try {
        await uploadCover(saved?.id ?? book.id, coverFile)
      } catch (e) {
        message.warning(`Đã lưu đầu sách nhưng tải ảnh bìa thất bại: ${getErrorMessage(e, 'lỗi không xác định')}`)
        setSaving(false)
        onSaved()
        return
      }
    }
    message.success(isEdit ? 'Đã cập nhật đầu sách' : 'Đã thêm đầu sách')
    setSaving(false)
    onSaved()
  }

  return (
    <Drawer
      title={isEdit ? `Sửa đầu sách: ${book.title}` : 'Thêm đầu sách'}
      open={open}
      onClose={onClose}
      size={overlayWidth}
      destroyOnHidden
      extra={
        <Space>
          <Button onClick={onClose}>Hủy</Button>
          <Button type="primary" loading={saving} onClick={submit}>
            Lưu
          </Button>
        </Space>
      }
    >
      <Form form={form} layout="vertical" preserve={false} initialValues={initialValues}>
        <Form.Item
          name="isbn"
          label="ISBN"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập ISBN' }]}
        >
          <Input />
        </Form.Item>
        <Form.Item
          name="title"
          label="Tên sách"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tên sách' }]}
        >
          <Input />
        </Form.Item>
        <Form.Item
          name="authorIds"
          label="Tác giả"
          rules={[{ required: true, type: 'array', min: 1, message: 'Chọn ít nhất một tác giả' }]}
        >
          <Select
            mode="multiple"
            showSearch={{ optionFilterProp: 'label' }}
            options={toOptions(options.authors)}
            placeholder="Chọn tác giả"
          />
        </Form.Item>
        <Form.Item name="categoryId" label="Thể loại" rules={[{ required: true, message: 'Vui lòng chọn thể loại' }]}>
          <Select
            showSearch={{ optionFilterProp: 'label' }}
            options={toOptions(options.categories)}
            placeholder="Chọn thể loại"
          />
        </Form.Item>
        <Form.Item
          name="publisherId"
          label="Nhà xuất bản"
          rules={[{ required: true, message: 'Vui lòng chọn nhà xuất bản' }]}
        >
          <Select
            showSearch={{ optionFilterProp: 'label' }}
            options={toOptions(options.publishers)}
            placeholder="Chọn nhà xuất bản"
          />
        </Form.Item>
        <Row gutter={16}>
          <Col xs={24} sm={10}>
            <Form.Item
              name="publishYear"
              label="Năm xuất bản"
              rules={[{ required: true, message: 'Vui lòng nhập năm xuất bản' }]}
            >
              <InputNumber min={1000} max={9999} precision={0} style={{ width: '100%' }} />
            </Form.Item>
          </Col>
          <Col xs={24} sm={14}>
            <Form.Item name="price" label="Giá (VND)">
              <InputNumber
                min={0}
                precision={0}
                step={1000}
                style={{ width: '100%' }}
                suffix="₫"
                formatter={(v) => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
                parser={(v) => (v ? Number(`${v}`.replace(/\./g, '')) : v)}
              />
            </Form.Item>
          </Col>
        </Row>
        <Form.Item name="description" label="Mô tả">
          <Input.TextArea rows={4} />
        </Form.Item>
        <Form.Item label="Ảnh bìa" extra="JPG hoặc PNG, tối đa 2MB">
          <Space align="start">
            {isEdit && !coverFile && <BookCover book={book} width={64} height={90} />}
            <Upload
              accept=".jpg,.jpeg,.png"
              maxCount={1}
              listType="picture"
              beforeUpload={beforeUpload}
              onRemove={() => setCoverFile(null)}
              fileList={coverFile ? [{ uid: coverFile.uid, name: coverFile.name, status: 'done' }] : []}
            >
              <Button icon={<UploadOutlined />}>Chọn ảnh bìa</Button>
            </Upload>
          </Space>
        </Form.Item>
      </Form>
    </Drawer>
  )
}
