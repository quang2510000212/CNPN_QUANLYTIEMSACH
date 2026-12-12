import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Form, InputNumber, Spin, message } from 'antd'
import { fetchLoanRules, updateLoanRules } from '../../../api/loanRules.js'
import { getErrorMessage, toFormFieldErrors } from '../../../api/errors.js'

const intRule = (label, min = 0) => [
  { required: true, message: `Vui lòng nhập ${label}` },
  { type: 'number', min, message: `${label} phải từ ${min} trở lên` },
]

export default function LoanRulesTab() {
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [saving, setSaving] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      form.setFieldsValue(await fetchLoanRules())
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được quy định mượn'))
    } finally {
      setLoading(false)
    }
  }, [form])

  useEffect(() => {
    load()
  }, [load])

  const save = async (values) => {
    setSaving(true)
    try {
      form.setFieldsValue(await updateLoanRules(values))
      message.success('Đã lưu quy định mượn')
    } catch (e) {
      const fields = toFormFieldErrors(e)
      if (fields.length) form.setFields(fields)
      message.error(getErrorMessage(e, 'Không lưu được quy định mượn'))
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
          <Button size="small" onClick={load}>
            Thử lại
          </Button>
        }
      />
    )
  }

  return (
    <Form form={form} layout="vertical" style={{ maxWidth: 480 }} onFinish={save}>
      <Form.Item name="loanDays" label="Số ngày mượn" rules={intRule('số ngày mượn', 1)}>
        <InputNumber min={1} precision={0} style={{ width: '100%' }} addonAfter="ngày" />
      </Form.Item>
      <Form.Item name="maxBooksStudent" label="Số sách tối đa (sinh viên)" rules={intRule('số sách tối đa', 1)}>
        <InputNumber min={1} precision={0} style={{ width: '100%' }} addonAfter="cuốn" />
      </Form.Item>
      <Form.Item name="maxBooksLecturer" label="Số sách tối đa (giảng viên)" rules={intRule('số sách tối đa', 1)}>
        <InputNumber min={1} precision={0} style={{ width: '100%' }} addonAfter="cuốn" />
      </Form.Item>
      <Form.Item name="finePerDay" label="Tiền phạt mỗi ngày trễ" rules={intRule('tiền phạt mỗi ngày')}>
        <InputNumber min={0} precision={0} step={1000} style={{ width: '100%' }} addonAfter="đ/ngày" />
      </Form.Item>
      <Form.Item
        name="damageFineRate"
        label="Tỷ lệ phạt hư hỏng (so với giá sách)"
        rules={intRule('tỷ lệ phạt hư hỏng')}
        extra="Ví dụ 0,5 = 50% giá sách"
      >
        <InputNumber min={0} step={0.1} style={{ width: '100%' }} />
      </Form.Item>
      <Form.Item
        name="lostFineRate"
        label="Tỷ lệ phạt mất sách (so với giá sách)"
        rules={intRule('tỷ lệ phạt mất sách')}
        extra="Ví dụ 1 = 100% giá sách"
      >
        <InputNumber min={0} step={0.1} style={{ width: '100%' }} />
      </Form.Item>
      <Form.Item name="holdDays" label="Số ngày giữ sách đặt trước" rules={intRule('số ngày giữ sách', 1)}>
        <InputNumber min={1} precision={0} style={{ width: '100%' }} addonAfter="ngày" />
      </Form.Item>
      <Form.Item name="maxRenewals" label="Số lần gia hạn tối đa" rules={intRule('số lần gia hạn')}>
        <InputNumber min={0} precision={0} style={{ width: '100%' }} addonAfter="lần" />
      </Form.Item>
      <Button type="primary" htmlType="submit" loading={saving}>
        Lưu quy định
      </Button>
    </Form>
  )
}
