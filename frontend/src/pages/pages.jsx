import { Button, Result } from 'antd'
import { useNavigate } from 'react-router-dom'
import Can from '../auth/Can.jsx'
import PlaceholderPage from './PlaceholderPage.jsx'

export const HomePage = () => (
  <PlaceholderPage
    title="Trang chủ"
    description="Chào mừng đến hệ thống thư viện phân quyền theo vai trò (Quản trị viên, Thủ thư, Độc giả)."
  />
)
export const ReadersPage = () => (
  <>
    <PlaceholderPage title="Độc giả" description="Quản lý thông tin và thẻ thư viện của độc giả." />
    <Can perm="READER_MANAGE">
      <Button type="primary">Thêm độc giả</Button>
    </Can>
  </>
)
export const LoansPage = () => (
  <PlaceholderPage title="Mượn trả" description="Lập phiếu mượn, trả sách và theo dõi hạn trả." />
)

function StatusResult({ status, title, subTitle }) {
  const navigate = useNavigate()
  return (
    <Result
      status={status}
      title={status === '403' ? '403' : '404'}
      subTitle={subTitle}
      extra={
        <Button type="primary" onClick={() => navigate('/')}>
          {title}
        </Button>
      }
    />
  )
}

export const ForbiddenPage = () => (
  <StatusResult status="403" title="Về trang chủ" subTitle="Bạn không có quyền truy cập trang này." />
)
export const NotFoundPage = () => (
  <StatusResult status="404" title="Về trang chủ" subTitle="Trang bạn tìm không tồn tại." />
)
