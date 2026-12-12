import { useState } from 'react'
import { Alert, Button, DatePicker, Input, Select, Space, Table, Typography } from 'antd'
import dayjs from 'dayjs'
import { fetchAuditLogs } from '../../../api/auditLogs.js'
import { useAsync } from '../../../hooks/useAsync.js'
import { AUDIT_ACTIONS } from './auditActions.js'

const PAGE_SIZE = 20
const EMPTY_PAGE = { content: [], totalElements: 0 }

export default function AuditLogsPage() {
  const [filters, setFilters] = useState({ username: '', action: undefined, range: null })
  const [paging, setPaging] = useState({ page: 0, size: PAGE_SIZE })

  const { data, loading, error, reload: load } = useAsync(
    () => {
      const [start, end] = filters.range ?? []
      return fetchAuditLogs({
        username: filters.username || undefined,
        action: filters.action,
        from: start ? start.startOf('day').toISOString() : undefined,
        to: end ? end.endOf('day').toISOString() : undefined,
        page: paging.page,
        size: paging.size,
      })
    },
    [filters, paging],
    { initialData: EMPTY_PAGE, errorMessage: 'Không tải được nhật ký hoạt động' },
  )

  const changeFilter = (patch) => {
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
            <Button size="small" onClick={load}>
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
        onChange={(p) => setPaging({ page: p.current - 1, size: p.pageSize })}
      />
    </div>
  )
}
