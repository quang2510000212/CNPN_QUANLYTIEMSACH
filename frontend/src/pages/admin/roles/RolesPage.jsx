import { Tabs, Typography } from 'antd'
import RolesTab from './RolesTab.jsx'
import PermissionMatrixTab from './PermissionMatrixTab.jsx'
import LoanRulesTab from './LoanRulesTab.jsx'

export default function RolesPage() {
  return (
    <div>
      <Typography.Title level={3}>Vai trò & quyền</Typography.Title>
      <Tabs
        items={[
          { key: 'roles', label: 'Vai trò', children: <RolesTab /> },
          { key: 'matrix', label: 'Ma trận quyền', children: <PermissionMatrixTab />, destroyOnHidden: true },
          { key: 'loan-rules', label: 'Quy định mượn', children: <LoanRulesTab /> },
        ]}
      />
    </div>
  )
}
