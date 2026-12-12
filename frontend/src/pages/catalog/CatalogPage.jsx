import { Tabs, Typography } from 'antd'
import CatalogTable from './CatalogTable.jsx'

const TABS = [
  { key: 'categories', label: 'Thể loại', itemLabel: 'thể loại' },
  { key: 'authors', label: 'Tác giả', itemLabel: 'tác giả' },
  { key: 'publishers', label: 'Nhà xuất bản', itemLabel: 'nhà xuất bản' },
]

export default function CatalogPage() {
  return (
    <div>
      <Typography.Title level={3}>Danh mục</Typography.Title>
      <Tabs
        items={TABS.map((t) => ({
          key: t.key,
          label: t.label,
          children: <CatalogTable resource={t.key} label={t.itemLabel} />,
        }))}
      />
    </div>
  )
}
