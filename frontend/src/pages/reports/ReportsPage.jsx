import { Tabs, Typography } from 'antd'
import DashboardTab from './DashboardTab.jsx'

export default function ReportsPage() {
  return (
    <div>
      <Typography.Title level={3}>Báo cáo</Typography.Title>
      <Tabs items={[{ key: 'overview', label: 'Tổng quan', children: <DashboardTab /> }]} />
    </div>
  )
}
