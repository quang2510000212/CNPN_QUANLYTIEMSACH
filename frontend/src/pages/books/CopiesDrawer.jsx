import { useState } from 'react'
import { Button, Drawer, Form, Input, Modal, Popconfirm, Select, Space, Table, Tag, message } from 'antd'
import { DeleteOutlined, EditOutlined, PlusOutlined } from '@ant-design/icons'
import { createCopy, deleteCopy, fetchCopies, updateCopy } from '../../api/books.js'
import { getErrorMessage, toFormFieldErrors } from '../../api/errors.js'
import { useAsync } from '../../hooks/useAsync.js'
import Can from '../../auth/Can.jsx'
import { COPY_STATUS, EDITABLE_STATUSES } from './copyStatus.js'
import { ErrorAlert } from '../../components/PageState.jsx'
import { useOverlayWidth } from '../../hooks/useResponsive.js'

/** Drawer quản lý bản sao của một đầu sách. onChanged: gọi khi thêm/sửa/xóa để làm mới số lượng. */
export default function CopiesDrawer({ book, onClose, onChanged }) {
  const overlayWidth = useOverlayWidth(640)
  const bookId = book?.id
  const {
    data: loaded,
    loading,
    error,
    reload: load,
  } = useAsync(() => fetchCopies(bookId), [bookId], {
    initialData: [],
    errorMessage: 'Không tải được danh sách bản sao',
    enabled: bookId != null,
  })
  const copies = loading ? [] : loaded
  const [editing, setEditing] = useState(null) // null = đóng, {} = thêm mới, copy = sửa
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()

  const isEdit = Boolean(editing?.id)
  const borrowed = editing?.status === 'BORROWED'

  const openModal = (copy) => {
    form.resetFields()
    form.setFieldsValue(copy ? { shelfLocation: copy.shelfLocation, status: copy.status } : {})
    setEditing(copy ?? {})
  }

  const submit = async () => {
    let values
    try {
      values = await form.validateFields()
    } catch {
      return
    }
    setSaving(true)
    try {
      if (isEdit) {
        await updateCopy(editing.id, {
          shelfLocation: values.shelfLocation?.trim() ?? '',
          status: borrowed ? 'BORROWED' : values.status,
        })
        message.success('Đã cập nhật bản sao')
      } else {
        await createCopy(bookId, {
          barcode: values.barcode.trim(),
          shelfLocation: values.shelfLocation?.trim() ?? '',
        })
        message.success('Đã thêm bản sao')
      }
      setEditing(null)
      load()
      onChanged?.()
    } catch (e) {
      const fields = toFormFieldErrors(e)
      if (fields.length) form.setFields(fields)
      message.error(getErrorMessage(e))
    } finally {
      setSaving(false)
    }
  }

  const remove = async (copy) => {
    try {
      await deleteCopy(copy.id)
      message.success('Đã xóa bản sao')
      load()
      onChanged?.()
    } catch (e) {
      if (e?.response?.status === 409) {
        message.error('Không xóa được: bản sao đang được mượn')
      } else {
        message.error(getErrorMessage(e, 'Không xóa được bản sao'))
      }
    }
  }

  const columns = [
    { title: 'Barcode', dataIndex: 'barcode' },
    { title: 'Vị trí kệ', dataIndex: 'shelfLocation' },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      render: (status) => {
        const s = COPY_STATUS[status]
        return <Tag color={s?.color}>{s?.label ?? status}</Tag>
      },
    },
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, copy) => (
        <Can perm="BOOK_MANAGE">
          <Space>
            <Button size="small" icon={<EditOutlined />} onClick={() => openModal(copy)}>
              Sửa
            </Button>
            <Popconfirm
              title={`Xóa bản sao ${copy.barcode}?`}
              okText="Xóa"
              cancelText="Hủy"
              okButtonProps={{ danger: true }}
              onConfirm={() => remove(copy)}
            >
              <Button size="small" danger icon={<DeleteOutlined />}>
                Xóa
              </Button>
            </Popconfirm>
          </Space>
        </Can>
      ),
    },
  ]

  return (
    <Drawer
      title={book ? `Bản sao: ${book.title}` : ''}
      open={Boolean(book)}
      onClose={onClose}
      size={overlayWidth}
      destroyOnHidden
    >
      {error && (
        <ErrorAlert message={error} onRetry={load} />
      )}
      <Can perm="BOOK_MANAGE">
        <div style={{ marginBottom: 16 }}>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openModal(null)}>
            Thêm bản sao
          </Button>
        </div>
      </Can>
      <Table
        scroll={{ x: 'max-content' }}
        rowKey="id"
        columns={columns}
        dataSource={copies}
        loading={loading}
        pagination={false}
        locale={{ emptyText: 'Đầu sách chưa có bản sao nào' }}
      />
      <Modal
        width={overlayWidth === '100%' ? '100%' : 520}
        title={isEdit ? `Sửa bản sao ${editing.barcode}` : 'Thêm bản sao'}
        open={editing !== null}
        onCancel={() => setEditing(null)}
        onOk={submit}
        okText="Lưu"
        cancelText="Hủy"
        confirmLoading={saving}
        destroyOnHidden
      >
        <Form form={form} layout="vertical">
          {!isEdit && (
            <Form.Item
              name="barcode"
              label="Barcode"
              rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập barcode' }]}
            >
              <Input />
            </Form.Item>
          )}
          <Form.Item name="shelfLocation" label="Vị trí kệ" rules={[{ max: 100, message: 'Tối đa 100 ký tự' }]}>
            <Input placeholder="Ví dụ: A1-03" />
          </Form.Item>
          {isEdit && (
            <Form.Item
              name="status"
              label="Trạng thái"
              extra={borrowed ? 'Bản sao đang được mượn, trạng thái chỉ thay đổi khi trả sách' : undefined}
              rules={[{ required: true, message: 'Chọn trạng thái' }]}
            >
              <Select
                disabled={borrowed}
                options={(borrowed ? ['BORROWED'] : EDITABLE_STATUSES).map((s) => ({
                  value: s,
                  label: COPY_STATUS[s].label,
                }))}
              />
            </Form.Item>
          )}
        </Form>
      </Modal>
    </Drawer>
  )
}
