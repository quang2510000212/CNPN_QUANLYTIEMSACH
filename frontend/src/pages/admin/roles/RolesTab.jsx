import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Form, Input, Modal, Popconfirm, Space, Table, Tag, message } from 'antd'
import { DeleteOutlined, EditOutlined, PlusOutlined } from '@ant-design/icons'
import { createRole, deleteRole, fetchRoles, updateRole } from '../../../api/roles.js'
import { getErrorMessage, toFormFieldErrors } from '../../../api/errors.js'

export const ROLE_NAME_PATTERN = /^[A-Z][A-Z0-9_]{2,30}$/

export default function RolesTab() {
  const [roles, setRoles] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [editing, setEditing] = useState(null) // null = đóng, {} = thêm mới, role = sửa
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()

  const load = useCallback(async () => {
    try {
      setRoles(await fetchRoles())
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được danh sách vai trò'))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const reload = () => {
    setLoading(true)
    setError(null)
    load()
  }

  const isEdit = Boolean(editing?.name)

  const openModal = (role) => {
    form.resetFields()
    form.setFieldsValue(role ? { name: role.name, description: role.description } : {})
    setEditing(role ?? {})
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
        await updateRole(editing.name, { description: values.description ?? '' })
        message.success('Đã cập nhật vai trò')
      } else {
        await createRole({ name: values.name, description: values.description ?? '' })
        message.success('Đã thêm vai trò')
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

  const remove = async (role) => {
    try {
      await deleteRole(role.name)
      message.success('Đã xóa vai trò')
      load()
    } catch (e) {
      message.error(getErrorMessage(e, 'Không xóa được vai trò'))
    }
  }

  const columns = [
    {
      title: 'Tên vai trò',
      dataIndex: 'name',
      render: (name, role) => (
        <Space>
          <strong>{name}</strong>
          {role.system && <Tag color="blue">Hệ thống</Tag>}
        </Space>
      ),
    },
    { title: 'Mô tả', dataIndex: 'description' },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 220,
      render: (_, role) => (
        <Space>
          <Button size="small" icon={<EditOutlined />} onClick={() => openModal(role)}>
            Sửa mô tả
          </Button>
          <Popconfirm
            title={`Xóa vai trò ${role.name}?`}
            okText="Xóa"
            cancelText="Hủy"
            okButtonProps={{ danger: true }}
            onConfirm={() => remove(role)}
            disabled={role.system}
          >
            <Button size="small" danger icon={<DeleteOutlined />} disabled={role.system}>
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
          Thêm vai trò
        </Button>
      </div>
      <Table
        rowKey="name"
        columns={columns}
        dataSource={roles}
        loading={loading}
        pagination={false}
        locale={{ emptyText: 'Chưa có vai trò nào' }}
      />
      <Modal
        title={isEdit ? `Sửa vai trò ${editing.name}` : 'Thêm vai trò'}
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
            label="Tên vai trò"
            extra="Chữ in hoa, số hoặc dấu gạch dưới, 3-31 ký tự, bắt đầu bằng chữ cái (ví dụ: ACCOUNTANT)"
            rules={[
              { required: true, message: 'Vui lòng nhập tên vai trò' },
              {
                pattern: ROLE_NAME_PATTERN,
                message: 'Tên phải khớp ^[A-Z][A-Z0-9_]{2,30}$ (chữ in hoa, số, dấu gạch dưới)',
              },
            ]}
          >
            <Input disabled={isEdit} />
          </Form.Item>
          <Form.Item name="description" label="Mô tả" rules={[{ max: 255, message: 'Tối đa 255 ký tự' }]}>
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  )
}
