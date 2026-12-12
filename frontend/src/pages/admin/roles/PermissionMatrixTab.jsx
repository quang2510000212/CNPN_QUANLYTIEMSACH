import { useCallback, useEffect, useMemo, useState } from 'react'
import { Alert, Button, Checkbox, Space, Table, Tag, Tooltip, message } from 'antd'
import { fetchRolePermissions, saveRolePermissions } from '../../../api/roles.js'
import { getErrorMessage } from '../../../api/errors.js'
import { buildRows } from './buildRows.js'

const sameSet = (a, b) => a.length === b.length && a.every((x) => b.includes(x))

export default function PermissionMatrixTab() {
  const [data, setData] = useState(null) // { roles, permissions, matrix }
  const [draft, setDraft] = useState({}) // role -> string[] (bản đang sửa)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [savingRole, setSavingRole] = useState(null)

  const load = useCallback(async () => {
    try {
      const result = await fetchRolePermissions()
      setData(result)
      setDraft(Object.fromEntries(result.roles.map((r) => [r.name, [...(result.matrix[r.name] ?? [])]])))
    } catch (e) {
      setError(getErrorMessage(e, 'Không tải được ma trận quyền'))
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

  const rows = useMemo(() => buildRows(data?.permissions ?? []), [data])

  const isDirty = (role) => !sameSet(draft[role] ?? [], data?.matrix[role] ?? [])
  const adminLosesRoleManage = () => draft.ADMIN !== undefined && !draft.ADMIN.includes('ROLE_MANAGE')

  const toggle = (role, code, checked) => {
    setDraft((prev) => {
      const current = prev[role] ?? []
      return { ...prev, [role]: checked ? [...current, code] : current.filter((c) => c !== code) }
    })
  }

  const save = async (role) => {
    setSavingRole(role)
    try {
      const result = await saveRolePermissions(role, draft[role])
      setData((prev) => ({ ...prev, matrix: { ...prev.matrix, [role]: result.permissions } }))
      setDraft((prev) => ({ ...prev, [role]: [...result.permissions] }))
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
          const checked = (draft[role.name] ?? []).includes(row.code)
          const changed = checked !== (data.matrix[role.name] ?? []).includes(row.code)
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
