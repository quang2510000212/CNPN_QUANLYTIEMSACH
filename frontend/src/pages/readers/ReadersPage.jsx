import { useCallback, useEffect, useState } from 'react'
import {
  Alert,
  Button,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Typography,
  message,
} from 'antd'
import { CalendarOutlined, EditOutlined, LockOutlined, PlusOutlined, UnlockOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import {
  createReader,
  exportReaders,
  extendReaderCard,
  fetchReaders,
  setReaderLocked,
  updateReader,
} from '../../api/readers.js'
import { getErrorMessage, toFormFieldErrors } from '../../api/errors.js'
import Can from '../../auth/Can.jsx'
import ExportExcelButton from '../../components/ExportExcelButton.jsx'

const PAGE_SIZE = 10
const TYPES = [
  { value: 'STUDENT', label: 'Sinh viên' },
  { value: 'LECTURER', label: 'Giảng viên' },
]
const STATUSES = [
  { value: 'ACTIVE', label: 'Đang hoạt động' },
  { value: 'LOCKED', label: 'Đã khóa' },
]
const typeLabel = (v) => TYPES.find((t) => t.value === v)?.label ?? v
const isExpired = (date) => Boolean(date) && dayjs(date).isBefore(dayjs(), 'day')

export default function ReadersPage() {
  const [filters, setFilters] = useState({ keyword: '', type: undefined, status: undefined })
  const [paging, setPaging] = useState({ page: 0, size: PAGE_SIZE })
  const [data, setData] = useState({ content: [], totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [dialog, setDialog] = useState(null) // { type: 'create' | 'edit' | 'extend', reader? }
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()

  const load = useCallback(async () => {
    try {
      setData(
        await fetchReaders({
          keyword: filters.keyword || undefined,
          type: filters.type,
          status: filters.status,
          page: paging.page,
          size: paging.size,
        }),
      )
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được danh sách độc giả'))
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

  const openDialog = (type, reader) => {
    form.resetFields()
    if (type === 'edit') {
      form.setFieldsValue({
        fullName: reader.fullName,
        email: reader.email,
        phone: reader.phone,
        type: reader.type,
        cardExpiry: reader.cardExpiry ? dayjs(reader.cardExpiry) : undefined,
      })
    } else if (type === 'extend') {
      form.setFieldsValue({ months: 12 })
    } else {
      form.setFieldsValue({ type: 'STUDENT', cardExpiry: dayjs().add(1, 'year') })
    }
    setDialog({ type, reader })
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
      if (dialog.type === 'extend') {
        await extendReaderCard(dialog.reader.id, values.months)
        message.success('Đã gia hạn thẻ')
      } else {
        const payload = {
          fullName: values.fullName.trim(),
          email: values.email.trim(),
          phone: values.phone?.trim() ?? '',
          type: values.type,
          cardExpiry: values.cardExpiry.format('YYYY-MM-DD'),
        }
        if (dialog.type === 'edit') {
          await updateReader(dialog.reader.id, payload)
          message.success('Đã cập nhật độc giả')
        } else {
          await createReader(payload)
          message.success('Đã thêm độc giả')
        }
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

  const toggleLock = async (reader) => {
    const locked = reader.status !== 'LOCKED'
    try {
      await setReaderLocked(reader.id, locked)
      message.success(locked ? 'Đã khóa thẻ độc giả' : 'Đã mở khóa thẻ độc giả')
      load()
    } catch (e) {
      message.error(getErrorMessage(e, 'Không đổi được trạng thái thẻ'))
    }
  }

  const columns = [
    { title: 'Mã thẻ', dataIndex: 'cardNumber' },
    { title: 'Họ tên', dataIndex: 'fullName' },
    { title: 'Email', dataIndex: 'email' },
    { title: 'SĐT', dataIndex: 'phone' },
    { title: 'Loại', dataIndex: 'type', render: typeLabel },
    {
      title: 'Hạn thẻ',
      dataIndex: 'cardExpiry',
      render: (v) =>
        v ? (
          <Typography.Text
            className={isExpired(v) ? 'card-expired' : undefined}
            type={isExpired(v) ? 'danger' : undefined}
            strong={isExpired(v)}
          >
            {dayjs(v).format('DD/MM/YYYY')}
            {isExpired(v) && ' (hết hạn)'}
          </Typography.Text>
        ) : (
          ''
        ),
    },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      render: (s) =>
        s === 'LOCKED' ? <Tag color="red">Đã khóa</Tag> : <Tag color="green">Đang hoạt động</Tag>,
    },
    { title: 'Đang mượn', dataIndex: 'activeLoans', align: 'center' },
    { title: 'Khoản phạt', dataIndex: 'unpaidFines', align: 'center' },
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, reader) => (
        <Can perm="READER_MANAGE">
          <Space wrap>
            <Button size="small" icon={<EditOutlined />} onClick={() => openDialog('edit', reader)}>
              Sửa
            </Button>
            <Button size="small" icon={<CalendarOutlined />} onClick={() => openDialog('extend', reader)}>
              Gia hạn
            </Button>
            <Popconfirm
              title={
                reader.status === 'LOCKED'
                  ? `Mở khóa thẻ ${reader.cardNumber}?`
                  : `Khóa thẻ ${reader.cardNumber}?`
              }
              okText={reader.status === 'LOCKED' ? 'Mở khóa' : 'Khóa'}
              cancelText="Hủy"
              onConfirm={() => toggleLock(reader)}
            >
              <Button
                size="small"
                danger={reader.status !== 'LOCKED'}
                icon={reader.status === 'LOCKED' ? <UnlockOutlined /> : <LockOutlined />}
              >
                {reader.status === 'LOCKED' ? 'Mở khóa' : 'Khóa'}
              </Button>
            </Popconfirm>
          </Space>
        </Can>
      ),
    },
  ]

  const titles = { create: 'Thêm độc giả', edit: 'Sửa độc giả', extend: 'Gia hạn thẻ' }

  return (
    <div>
      <Typography.Title level={3}>Độc giả</Typography.Title>
      <Space wrap style={{ marginBottom: 16 }}>
        <Input.Search
          allowClear
          placeholder="Tìm theo mã thẻ, họ tên, email"
          style={{ width: 300 }}
          onSearch={(value) => changeFilter({ keyword: value.trim() })}
        />
        <Select
          allowClear
          placeholder="Loại độc giả"
          style={{ width: 160 }}
          options={TYPES}
          value={filters.type}
          onChange={(type) => changeFilter({ type })}
          aria-label="Lọc theo loại"
        />
        <Select
          allowClear
          placeholder="Trạng thái"
          style={{ width: 170 }}
          options={STATUSES}
          value={filters.status}
          onChange={(status) => changeFilter({ status })}
          aria-label="Lọc theo trạng thái"
        />
        <Can perm="READER_MANAGE">
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openDialog('create')}>
            Thêm độc giả
          </Button>
        </Can>
        <Can perm="READER_VIEW">
          <ExportExcelButton
            onExport={() =>
              exportReaders({
                keyword: filters.keyword || undefined,
                type: filters.type,
                status: filters.status,
              })
            }
            fallbackName="doc-gia.xlsx"
          />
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
        locale={{ emptyText: 'Không có độc giả phù hợp' }}
        scroll={{ x: 'max-content' }}
        pagination={{
          current: paging.page + 1,
          pageSize: paging.size,
          total: data.totalElements,
          showSizeChanger: true,
          showTotal: (total) => `Tổng ${total} độc giả`,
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
          {dialog?.type === 'extend' ? (
            <Form.Item
              name="months"
              label="Số tháng gia hạn"
              extra={
                dialog.reader.cardExpiry
                  ? `Hạn thẻ hiện tại: ${dayjs(dialog.reader.cardExpiry).format('DD/MM/YYYY')}`
                  : undefined
              }
              rules={[{ required: true, message: 'Vui lòng nhập số tháng' }]}
            >
              <InputNumber min={1} max={60} precision={0} style={{ width: 160 }} />
            </Form.Item>
          ) : (
            <>
              <Form.Item
                name="fullName"
                label="Họ tên"
                rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập họ tên' }]}
              >
                <Input />
              </Form.Item>
              <Form.Item
                name="email"
                label="Email"
                rules={[
                  { required: true, whitespace: true, message: 'Vui lòng nhập email' },
                  { type: 'email', message: 'Email không hợp lệ' },
                ]}
              >
                <Input />
              </Form.Item>
              <Form.Item
                name="phone"
                label="Số điện thoại"
                rules={[{ pattern: /^[0-9+\s.-]{8,15}$/, message: 'Số điện thoại không hợp lệ' }]}
              >
                <Input />
              </Form.Item>
              <Form.Item name="type" label="Loại độc giả" rules={[{ required: true, message: 'Chọn loại độc giả' }]}>
                <Select options={TYPES} />
              </Form.Item>
              <Form.Item
                name="cardExpiry"
                label="Hạn thẻ"
                rules={[{ required: true, message: 'Vui lòng chọn hạn thẻ' }]}
              >
                <DatePicker format="DD/MM/YYYY" style={{ width: 200 }} />
              </Form.Item>
            </>
          )}
        </Form>
      </Modal>
    </div>
  )
}
