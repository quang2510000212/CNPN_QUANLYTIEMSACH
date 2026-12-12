import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, DatePicker, Input, Select, Space, Table, Typography } from 'antd'
import dayjs from 'dayjs'
import { fetchAuditLogs } from '../../../api/auditLogs.js'
import { getErrorMessage } from '../../../api/errors.js'

// Giá trị `action` theo api-contract.md mục 4.
export const AUDIT_ACTIONS = [
  'LOGIN',
  'LOGIN_ERROR',
  'CREATE',
  'UPDATE',
  'DELETE',
  'BORROW',
  'RETURN',
  'PERMISSION_CHANGE',
]

const PAGE_SIZE = 20

export default function AuditLogsPage() {
  const [filters, setFilters] = useState({ username: '', action: undefined, range: null })
  const [paging, setPaging] = useState({ page: 0, size: PAGE_SIZE })
  const [data, setData] = useState({ content: [], totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  const load = useCallback(async () => {
    const [start, end] = filters.range ?? []
    try {
      setData(
        await fetchAuditLogs({
          username: filters.username || undefined,
          action: filters.action,
          from: start ? start.startOf('day').toISOString() : undefined,
          to: end ? end.endOf('day').toISOString() : undefined,
          page: paging.page,
          size: paging.size,
        }),
      )
      setError(null)
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được nhật ký hoạt động'))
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

  const columns = [
    {
      title: 'Thời gian',
      dataIndex: 'createdAt',
      width: 170,
      render: (v) => (v ? dayjs(v).format('DD/MM/YYYY HH:mm:ss') : ''),
    },
    { title: 'Người dùng', dataIndex: 'username' },
    { title: 'Hành động', dataIndex: 'action' },
    { title: 'Đối tượng', dataIndex: 'entityType' },
    { title: 'Mã đối tượng', dataIndex: 'entityId' },
    { title: 'Chi tiết', dataIndex: 'detail', ellipsis: true },
    { title: 'Địa chỉ IP', dataIndex: 'ipAddress' },
  ]

  return (
    <div>
      <Typography.Title level={3}>Nhật ký hoạt động</Typography.Title>
      <Space wrap style={{ marginBottom: 16 }}>
        <Input.Search
          allowClear
          placeholder="Lọc theo tên đăng nhập"
          style={{ width: 240 }}
          onSearch={(value) => changeFilter({ username: value.trim() })}
        />
        <Select
          allowClear
          placeholder="Lọc theo hành động"
          style={{ width: 220 }}
          options={AUDIT_ACTIONS.map((a) => ({ value: a, label: a }))}
          value={filters.action}
          onChange={(action) => changeFilter({ action })}
          aria-label="Lọc theo hành động"
        />
        <DatePicker.RangePicker
          value={filters.range}
          format="DD/MM/YYYY"
          placeholder={['Từ ngày', 'Đến ngày']}
          onChange={(range) => changeFilter({ range })}
        />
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
        locale={{ emptyText: 'Không có bản ghi nhật ký' }}
        scroll={{ x: 'max-content' }}
        pagination={{
          current: paging.page + 1,
          pageSize: paging.size,
          total: data.totalElements,
          showSizeChanger: true,
          showTotal: (total) => `Tổng ${total} bản ghi`,
        }}
        onChange={(p) => {
          setLoading(true)
          setPaging({ page: p.current - 1, size: p.pageSize })
        }}
      />
    </div>
  )
}
