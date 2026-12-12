import { useCallback, useEffect, useState } from 'react'
import {
  Alert,
  Button,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Switch,
  Table,
  Tag,
  Tooltip,
  Typography,
  message,
} from 'antd'
import { EditOutlined, MailOutlined, PlusOutlined, TeamOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { useAuth } from '../../../auth/useAuth.js'
import { fetchRoles } from '../../../api/roles.js'
import {
  createUser,
  fetchUsers,
  resetUserPassword,
  setUserEnabled,
  setUserRoles,
  updateUser,
} from '../../../api/users.js'
import { getErrorMessage, toFormFieldErrors } from '../../../api/errors.js'

const PAGE_SIZE = 10
const fullName = (u) => [u.lastName, u.firstName].filter(Boolean).join(' ')

export default function UsersPage() {
  const { user: me } = useAuth()
  const [roleOptions, setRoleOptions] = useState([])
  const [filters, setFilters] = useState({ search: '', role: undefined, enabled: undefined })
  const [paging, setPaging] = useState({ page: 0, size: PAGE_SIZE })
  const [data, setData] = useState({ content: [], totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [dialog, setDialog] = useState(null) // { type: 'create' | 'edit' | 'roles', user? }
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()

  useEffect(() => {
    fetchRoles()
      .then((roles) => setRoleOptions(roles.map((r) => ({ value: r.name, label: r.name }))))
      .catch(() => {})
  }, [])

  const load = useCallback(async () => {
    try {
      setData(
        await fetchUsers({
          search: filters.search || undefined,
          role: filters.role,
          enabled: filters.enabled,
          page: paging.page,
          size: paging.size,
        }),
      )
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được danh sách người dùng'))
    } finally {
      setLoading(false)
    }
  }, [filters, paging])

  useEffect(() => {
    load()
  }, [load])

  const changeFilter = (patch) => {
    setLoading(true)
    setFilters((f) => ({ ...f, ...patch }))
    setPaging((p) => ({ ...p, page: 0 }))
  }

  const openDialog = (type, user) => {
    form.resetFields()
    if (type === 'edit') {
      form.setFieldsValue({ email: user.email, firstName: user.firstName, lastName: user.lastName })
    } else if (type === 'roles') {
      form.setFieldsValue({ roles: user.roles ?? [] })
    } else {
      form.setFieldsValue({ roles: ['READER'] })
    }
    setDialog({ type, user })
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
      if (dialog.type === 'create') {
        await createUser(values)
        message.success('Đã tạo người dùng')
      } else if (dialog.type === 'edit') {
        await updateUser(dialog.user.id, {
          email: values.email,
          firstName: values.firstName,
          lastName: values.lastName,
        })
        message.success('Đã cập nhật thông tin')
      } else {
        await setUserRoles(dialog.user.id, values.roles)
        message.success('Đã cập nhật vai trò')
      }
      setDialog(null)
      load()
    } catch (e) {
      const fields = toFormFieldErrors(e)
      if (fields.length) form.setFields(fields)
      message.error(getErrorMessage(e))
    } finally {
      setSaving(false)
    }
  }

  const toggleEnabled = async (user, enabled) => {
    try {
      await setUserEnabled(user.id, enabled)
      message.success(enabled ? 'Đã mở khóa tài khoản' : 'Đã khóa tài khoản')
      load()
    } catch (e) {
      message.error(getErrorMessage(e, 'Không đổi được trạng thái tài khoản'))
    }
  }

  const sendReset = async (user) => {
    try {
      await resetUserPassword(user.id)
      message.success(`Đã gửi email đặt lại mật khẩu tới ${user.email}`)
    } catch (e) {
      message.error(getErrorMessage(e, 'Không gửi được email đặt lại mật khẩu'))
    }
  }

  const columns = [
    { title: 'Tên đăng nhập', dataIndex: 'username' },
    { title: 'Họ tên', key: 'fullName', render: (_, u) => fullName(u) },
    { title: 'Email', dataIndex: 'email' },
    {
      title: 'Vai trò',
      dataIndex: 'roles',
      render: (roles) => (roles ?? []).map((r) => <Tag key={r}>{r}</Tag>),
    },
    {
      title: 'Hoạt động',
      dataIndex: 'enabled',
      align: 'center',
      render: (enabled, u) => {
        const self = u.id === me?.id
        return (
          <Tooltip title={self ? 'Không thể tự khóa tài khoản của chính mình' : ''}>
            <Switch
              checked={enabled}
              disabled={self}
              aria-label={`Bật/tắt ${u.username}`}
              onChange={(checked) => toggleEnabled(u, checked)}
            />
          </Tooltip>
        )
      },
    },
    {
      title: 'Ngày tạo',
      dataIndex: 'createdAt',
      render: (v) => (v ? dayjs(v).format('DD/MM/YYYY') : ''),
    },
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, u) => (
        <Space wrap>
          <Button size="small" icon={<EditOutlined />} onClick={() => openDialog('edit', u)}>
            Sửa
          </Button>
          <Button size="small" icon={<TeamOutlined />} onClick={() => openDialog('roles', u)}>
            Đổi vai trò
          </Button>
          <Popconfirm
            title={`Gửi email đặt lại mật khẩu tới ${u.email}?`}
            okText="Gửi"
            cancelText="Hủy"
            onConfirm={() => sendReset(u)}
          >
            <Button size="small" icon={<MailOutlined />}>
              Đặt lại mật khẩu
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ]

  const titles = { create: 'Tạo người dùng', edit: 'Sửa thông tin', roles: 'Đổi vai trò' }
  const required = (label) => ({ required: true, whitespace: true, message: `Vui lòng nhập ${label}` })

  return (
    <div>
      <Typography.Title level={3}>Người dùng</Typography.Title>
      <Space wrap style={{ marginBottom: 16 }}>
        <Input.Search
          allowClear
          placeholder="Tìm theo tên đăng nhập, email, họ tên"
          style={{ width: 320 }}
          onSearch={(value) => changeFilter({ search: value.trim() })}
        />
        <Select
          allowClear
          placeholder="Lọc theo vai trò"
          style={{ width: 180 }}
          options={roleOptions}
          value={filters.role}
          onChange={(role) => changeFilter({ role })}
          aria-label="Lọc theo vai trò"
        />
        <Select
          allowClear
          placeholder="Lọc theo trạng thái"
          style={{ width: 180 }}
          options={[
            { value: true, label: 'Đang hoạt động' },
            { value: false, label: 'Đã khóa' },
          ]}
          value={filters.enabled}
          onChange={(enabled) => changeFilter({ enabled })}
          aria-label="Lọc theo trạng thái"
        />
        <Button type="primary" icon={<PlusOutlined />} onClick={() => openDialog('create')}>
          Tạo người dùng
        </Button>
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
        locale={{ emptyText: 'Không có người dùng phù hợp' }}
        scroll={{ x: 'max-content' }}
        pagination={{
          current: paging.page + 1,
          pageSize: paging.size,
          total: data.totalElements,
          showSizeChanger: true,
          showTotal: (total) => `Tổng ${total} người dùng`,
        }}
        onChange={(p) => {
          setLoading(true)
          setPaging({ page: p.current - 1, size: p.pageSize })
        }}
      />
      <Modal
        title={dialog ? titles[dialog.type] : ''}
        open={dialog !== null}
        onCancel={() => setDialog(null)}
        onOk={submit}
        okText="Lưu"
        cancelText="Hủy"
        confirmLoading={saving}
        destroyOnHidden
      >
        <Form form={form} layout="vertical">
          {dialog?.type === 'create' && (
            <Form.Item name="username" label="Tên đăng nhập" rules={[required('tên đăng nhập')]}>
              <Input autoComplete="off" />
            </Form.Item>
          )}
          {(dialog?.type === 'create' || dialog?.type === 'edit') && (
            <>
              <Form.Item
                name="email"
                label="Email"
                rules={[required('email'), { type: 'email', message: 'Email không hợp lệ' }]}
              >
                <Input />
              </Form.Item>
              <Form.Item name="lastName" label="Họ" rules={[required('họ')]}>
                <Input />
              </Form.Item>
              <Form.Item name="firstName" label="Tên" rules={[required('tên')]}>
                <Input />
              </Form.Item>
            </>
          )}
          {dialog?.type === 'create' && (
            <Form.Item
              name="password"
              label="Mật khẩu tạm"
              extra="Người dùng sẽ phải đổi mật khẩu khi đăng nhập lần đầu"
              rules={[required('mật khẩu tạm'), { min: 8, message: 'Mật khẩu tối thiểu 8 ký tự' }]}
            >
              <Input.Password autoComplete="new-password" />
            </Form.Item>
          )}
          {(dialog?.type === 'create' || dialog?.type === 'roles') && (
            <Form.Item
              name="roles"
              label="Vai trò"
              rules={[{ required: true, type: 'array', min: 1, message: 'Chọn ít nhất một vai trò' }]}
            >
              <Select mode="multiple" options={roleOptions} placeholder="Chọn vai trò" />
            </Form.Item>
          )}
        </Form>
      </Modal>
    </div>
  )
}
