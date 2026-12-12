import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Descriptions, Form, Input, Spin, Tabs, Tag, Typography, message } from 'antd'
import dayjs from 'dayjs'
import { fetchMyProfile, updateMyProfile } from '../../api/me.js'
import { getErrorMessage, toFormFieldErrors } from '../../api/errors.js'
import LoansTab from './LoansTab.jsx'
import FinesTab from './FinesTab.jsx'
import ReservationsTab from './ReservationsTab.jsx'

const READER_TYPES = { STUDENT: 'Sinh viên', LECTURER: 'Giảng viên' }
const READER_STATUS = {
  ACTIVE: <Tag color="success">Đang hoạt động</Tag>,
  LOCKED: <Tag color="error">Đã khóa</Tag>,
}

function ProfileTab() {
  const [profile, setProfile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()

  const load = useCallback(async () => {
    try {
      const data = await fetchMyProfile()
      setProfile(data)
      setError(null)
    } catch (e) {
      setError(
        e?.response?.status === 404
          ? 'Tài khoản của bạn không có hồ sơ độc giả.'
          : getErrorMessage(e, 'Không tải được hồ sơ'),
      )
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const save = async (values) => {
    setSaving(true)
    try {
      const updated = await updateMyProfile({ fullName: values.fullName.trim(), phone: values.phone.trim() })
      setProfile(updated)
      message.success('Đã cập nhật hồ sơ')
    } catch (e) {
      const fields = toFormFieldErrors(e)
      if (fields.length) form.setFields(fields)
      message.error(getErrorMessage(e, 'Không cập nhật được hồ sơ'))
    } finally {
      setSaving(false)
    }
  }

  if (loading) return <Spin style={{ display: 'block', margin: 48 }} />
  if (error) {
    return (
      <Alert
        type="error"
        showIcon
        message={error}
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
    )
  }

  return (
    <>
      {!profile.phone && (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          message="Hồ sơ của bạn chưa có số điện thoại"
          description="Vui lòng cập nhật số điện thoại bên dưới để thư viện có thể liên hệ khi cần."
        />
      )}
      <Descriptions bordered size="small" column={{ xs: 1, md: 2 }} style={{ marginBottom: 24 }}>
        <Descriptions.Item label="Mã thẻ">{profile.cardNumber}</Descriptions.Item>
        <Descriptions.Item label="Loại độc giả">{READER_TYPES[profile.type] ?? profile.type}</Descriptions.Item>
        <Descriptions.Item label="Hạn thẻ">
          {profile.cardExpiry ? dayjs(profile.cardExpiry).format('DD/MM/YYYY') : ''}
        </Descriptions.Item>
        <Descriptions.Item label="Trạng thái">{READER_STATUS[profile.status] ?? profile.status}</Descriptions.Item>
        <Descriptions.Item label="Email">{profile.email}</Descriptions.Item>
      </Descriptions>
      <Form
        form={form}
        layout="vertical"
        style={{ maxWidth: 480 }}
        initialValues={{ fullName: profile.fullName, phone: profile.phone ?? '' }}
        onFinish={save}
      >
        <Form.Item
          name="fullName"
          label="Họ tên"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập họ tên' }]}
        >
          <Input />
        </Form.Item>
        <Form.Item
          name="phone"
          label="Số điện thoại"
          rules={[
            { required: true, whitespace: true, message: 'Vui lòng nhập số điện thoại' },
            { pattern: /^[0-9+\s().-]{8,15}$/, message: 'Số điện thoại không hợp lệ' },
          ]}
        >
          <Input />
        </Form.Item>
        <Button type="primary" htmlType="submit" loading={saving}>
          Lưu hồ sơ
        </Button>
      </Form>
    </>
  )
}

export default function ProfilePage() {
  return (
    <div>
      <Typography.Title level={3}>Cá nhân</Typography.Title>
      <Tabs
        items={[
          { key: 'profile', label: 'Hồ sơ', children: <ProfileTab /> },
          { key: 'loans', label: 'Sách đang mượn', children: <LoansTab status="ACTIVE" /> },
          { key: 'history', label: 'Lịch sử', children: <LoansTab status="RETURNED" /> },
          { key: 'fines', label: 'Phạt', children: <FinesTab /> },
          { key: 'reservations', label: 'Đặt trước', children: <ReservationsTab /> },
        ]}
      />
    </div>
  )
}
