import { useMemo, useState } from 'react'
import { Alert, Button, Checkbox, Space, Table, Tag, Tooltip, message } from 'antd'
import { fetchRolePermissions, saveRolePermissions } from '../../../api/roles.js'
import { getErrorMessage } from '../../../api/errors.js'
import { useAsync } from '../../../hooks/useAsync.js'
import { buildRows } from './buildRows.js'

const sameSet = (a, b) => a.length === b.length && a.every((x) => b.includes(x))

export default function PermissionMatrixTab() {
  const { data, loading, error, reload } = useAsync(fetchRolePermissions, [], {
    errorMessage: 'Không tải được ma trận quyền',
  })
  const [local, setLocal] = useState({ source: null, saved: {}, edits: {} }) // theo từng lần tải: đã lưu / đang sửa
  const [savingRole, setSavingRole] = useState(null)

  const current = local.source === data ? local : { source: data, saved: {}, edits: {} }
  const matrix = (role) => current.saved[role] ?? data?.matrix[role] ?? []
  const draft = (role) => current.edits[role] ?? matrix(role)
  const rows = useMemo(() => buildRows(data?.permissions ?? []), [data])

  const isDirty = (role) => !sameSet(draft(role), matrix(role))
  const adminLosesRoleManage = () => current.edits.ADMIN !== undefined && !current.edits.ADMIN.includes('ROLE_MANAGE')

  const toggle = (role, code, checked) => {
    setLocal((prev) => {
      const base = prev.source === data ? prev : { source: data, saved: {}, edits: {} }
      const cur = base.edits[role] ?? base.saved[role] ?? data?.matrix[role] ?? []
      const next = checked ? [...cur, code] : cur.filter((c) => c !== code)
      return { ...base, edits: { ...base.edits, [role]: next } }
    })
  }

  const save = async (role) => {
    setSavingRole(role)
    try {
      const result = await saveRolePermissions(role, draft(role))
      setLocal((prev) => {
        const base = prev.source === data ? prev : { source: data, saved: {}, edits: {} }
        const { [role]: _removed, ...edits } = base.edits
        return { ...base, saved: { ...base.saved, [role]: [...result.permissions] }, edits }
      })
      message.success(`Đã lưu quyền của vai trò ${role}`)
    } catch (e) {
      message.error(getErrorMessage(e, 'Không lưu được phân quyền'))
    } finally {
      setSavingRole(null)
    }
  }

  const columns = [
    {
      title: 'Quyền',
      dataIndex: 'code',
      fixed: 'left',
      width: 300,
      onCell: (row) => (row.group ? { colSpan: (data?.roles.length ?? 0) + 1 } : {}),
      render: (code, row) =>
        row.group ? (
          <strong>Module: {row.module}</strong>
        ) : (
          <div>
            <div>{code}</div>
            {row.description && <small style={{ color: '#888' }}>{row.description}</small>}
          </div>
        ),
    },
    ...(data?.roles ?? []).map((role) => {
      const dirty = isDirty(role.name)
      const blocked = role.name === 'ADMIN' && adminLosesRoleManage()
      return {
        title: (
          <Space direction="vertical" size={4} align="center">
            <span>
              {role.name} {dirty && <Tag color="orange">Chưa lưu</Tag>}
            </span>
            <Tooltip title={blocked ? 'Không được bỏ ROLE_MANAGE khỏi ADMIN' : ''}>
              <Button
                size="small"
                type="primary"
                disabled={!dirty || blocked}
                loading={savingRole === role.name}
                onClick={() => save(role.name)}
                aria-label={`Lưu ${role.name}`}
              >
                Lưu
              </Button>
            </Tooltip>
          </Space>
        ),
        key: role.name,
        align: 'center',
        width: 150,
        onCell: (row) => (row.group ? { colSpan: 0 } : {}),
        render: (_, row) => {
          if (row.group) return null
          const checked = draft(role.name).includes(row.code)
          const changed = checked !== matrix(role.name).includes(row.code)
          return (
            <Checkbox
              checked={checked}
              aria-label={`${role.name} - ${row.code}`}
              onChange={(e) => toggle(role.name, row.code, e.target.checked)}
              style={changed ? { background: '#fff7e6', padding: 4, borderRadius: 4 } : undefined}
            />
          )
        },
      }
    }),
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
      {adminLosesRoleManage() && (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          message="Không thể bỏ quyền ROLE_MANAGE khỏi vai trò ADMIN: nếu không, sẽ không còn ai quản lý được phân quyền. Hãy tick lại ô này trước khi lưu."
        />
      )}
      <Table
        rowKey="key"
        columns={columns}
        dataSource={rows}
        loading={loading}
        pagination={false}
        bordered
        scroll={{ x: 'max-content' }}
        locale={{ emptyText: 'Chưa có dữ liệu phân quyền' }}
      />
    </>
  )
}
