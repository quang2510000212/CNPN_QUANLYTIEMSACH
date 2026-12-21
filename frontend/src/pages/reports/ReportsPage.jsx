import { Tabs, Typography } from 'antd'
import DashboardTab from './DashboardTab.jsx'
import ExportReportsTab from './ExportReportsTab.jsx'

export default function ReportsPage() {
  return (
    <div>
      <Typography.Title level={3}>Báo cáo</Typography.Title>
      <Tabs
        items={[
          { key: 'overview', label: 'Tổng quan', children: <DashboardTab /> },
          { key: 'export', label: 'Xuất báo cáo', children: <ExportReportsTab /> },
        ]}
      />
    </div>
  )
}
