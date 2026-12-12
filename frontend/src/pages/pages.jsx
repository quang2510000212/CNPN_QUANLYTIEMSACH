import { Button, Result } from 'antd'
import { useNavigate } from 'react-router-dom'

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
