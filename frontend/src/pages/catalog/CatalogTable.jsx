import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Form, Input, Modal, Popconfirm, Space, Table, message } from 'antd'
import { DeleteOutlined, EditOutlined, PlusOutlined } from '@ant-design/icons'
import {
  createCatalogItem,
  deleteCatalogItem,
  fetchCatalog,
  updateCatalogItem,
} from '../../api/catalog.js'
import { getErrorMessage, toFormFieldErrors } from '../../api/errors.js'

/**
 * Bảng CRUD dùng chung cho thể loại / tác giả / nhà xuất bản.
 * resource: 'categories' | 'authors' | 'publishers'; label: tên hiển thị thường ("thể loại").
 */
export default function CatalogTable({ resource, label }) {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [editing, setEditing] = useState(null) // null = đóng, {} = thêm mới, item = sửa
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()

  const load = useCallback(async () => {
    try {
      setItems(await fetchCatalog(resource))
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, `Không tải được danh sách ${label}`))
    } finally {
      setLoading(false)
    }
  }, [resource, label])

  useEffect(() => {
    load()
  }, [load])

  const reload = () => {
    setLoading(true)
    load()
  }

  const isEdit = Boolean(editing?.id)

  const openModal = (item) => {
    form.resetFields()
    form.setFieldsValue(item ? { name: item.name, description: item.description } : {})
    setEditing(item ?? {})
  }

  const submit = async () => {
    let values
    try {
      values = await form.validateFields()
    } catch {
      return
    }
    const payload = { name: values.name.trim(), description: values.description ?? '' }
    setSaving(true)
    try {
      if (isEdit) {
        await updateCatalogItem(resource, editing.id, payload)
        message.success(`Đã cập nhật ${label}`)
      } else {
        await createCatalogItem(resource, payload)
        message.success(`Đã thêm ${label}`)
      }
      setEditing(null)
      load()
    } catch (e) {
      const fields = toFormFieldErrors(e)
      if (fields.length) form.setFields(fields)
      message.error(getErrorMessage(e))
    } finally {
      setSaving(false)
    }
  }

  const remove = async (item) => {
    try {
      await deleteCatalogItem(resource, item.id)
      message.success(`Đã xóa ${label}`)
      load()
    } catch (e) {
      if (e?.response?.status === 409) {
        message.error(`Không xóa được: ${label} "${item.name}" đang được sách sử dụng`)
      } else {
        message.error(getErrorMessage(e, `Không xóa được ${label}`))
      }
    }
  }

  const columns = [
    { title: 'Tên', dataIndex: 'name' },
    { title: 'Mô tả', dataIndex: 'description' },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 180,
      render: (_, item) => (
        <Space>
          <Button size="small" icon={<EditOutlined />} onClick={() => openModal(item)}>
            Sửa
          </Button>
          <Popconfirm
            title={`Xóa ${label} "${item.name}"?`}
            okText="Xóa"
            cancelText="Hủy"
            okButtonProps={{ danger: true }}
            onConfirm={() => remove(item)}
          >
            <Button size="small" danger icon={<DeleteOutlined />}>
              Xóa
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ]

  return (
    <>
      {error && (
        <Alert
          type="error"
          showIcon
          message={error}
          style={{ marginBottom: 16 }}
          action={
            <Button size="small" onClick={reload}>
              Thử lại
            </Button>
          }
        />
      )}
      <div style={{ marginBottom: 16 }}>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => openModal(null)}>
          Thêm {label}
        </Button>
      </div>
      <Table
        rowKey="id"
        columns={columns}
        dataSource={items}
        loading={loading}
        locale={{ emptyText: `Chưa có ${label} nào` }}
        pagination={{ pageSize: 10, hideOnSinglePage: true }}
      />
      <Modal
        title={isEdit ? `Sửa ${label}` : `Thêm ${label}`}
        open={editing !== null}
        onCancel={() => setEditing(null)}
        onOk={submit}
        okText="Lưu"
        cancelText="Hủy"
        confirmLoading={saving}
        destroyOnHidden
      >
        <Form form={form} layout="vertical">
          <Form.Item
            name="name"
            label="Tên"
            rules={[
              { required: true, whitespace: true, message: `Vui lòng nhập tên ${label}` },
              { max: 255, message: 'Tối đa 255 ký tự' },
            ]}
          >
            <Input />
          </Form.Item>
          <Form.Item name="description" label="Mô tả" rules={[{ max: 1000, message: 'Tối đa 1000 ký tự' }]}>
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  )
}
