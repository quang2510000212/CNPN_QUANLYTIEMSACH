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
export const BooksPage = () => (
  <>
    <PlaceholderPage title="Quản lý sách" description="Tra cứu, thêm, sửa và nhập sách vào thư viện." />
    <Can perm="BOOK_MANAGE">
      <Button type="primary">Thêm sách</Button>
    </Can>
  </>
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
export const RolesPage = () => (
  <PlaceholderPage title="Vai trò & quyền" description="Xem và quản lý vai trò cùng các quyền được gán." />
)
export const UsersPage = () => (
  <PlaceholderPage title="Người dùng" description="Quản lý tài khoản người dùng và vai trò của họ." />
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
