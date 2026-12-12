import { useState } from 'react'
import { Button, message } from 'antd'
import { FileExcelOutlined } from '@ant-design/icons'
import { getBlobErrorMessage, saveFile } from '../utils/download.js'

/**
 * Nút "Xuất Excel": gọi `onExport()` (trả về phản hồi axios dạng blob) rồi lưu file.
 * Hiện loading trên nút khi đang tải.
 */
export default function ExportExcelButton({ onExport, fallbackName, children = 'Xuất Excel' }) {
  const [loading, setLoading] = useState(false)

  const click = async () => {
    setLoading(true)
    try {
      saveFile(await onExport(), fallbackName)
    } catch (e) {
      message.error(await getBlobErrorMessage(e, 'Không xuất được file Excel'))
    } finally {
      setLoading(false)
    }
  }

  return (
    <Button icon={<FileExcelOutlined />} loading={loading} onClick={click}>
      {children}
    </Button>
  )
}
