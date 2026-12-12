import { useState } from 'react'
import { Alert, Button, Checkbox, Modal, Result, Space, Table, Upload, message } from 'antd'
import { DownloadOutlined, InboxOutlined } from '@ant-design/icons'
import { downloadImportTemplate, importBooks } from '../../api/books.js'
import { getBlobErrorMessage, saveFile } from '../../utils/download.js'

export const MAX_IMPORT_SIZE = 5 * 1024 * 1024

/** Trả về thông báo lỗi nếu file không hợp lệ, ngược lại null. */
export function validateImportFile(file) {
  if (!/\.xlsx$/i.test(file.name ?? '')) return 'Chỉ nhận file .xlsx'
  if (file.size > MAX_IMPORT_SIZE) return 'File vượt quá 5MB'
  return null
}

const ERROR_COLUMNS = [
  { title: 'Dòng', dataIndex: 'row', width: 90 },
  { title: 'Lỗi', dataIndex: 'message' },
]

/** Modal import sách từ Excel (KAN-126). */
export default function ImportBooksModal({ open, onClose, onImported }) {
  const [file, setFile] = useState(null)
  const [skipErrors, setSkipErrors] = useState(false)
  const [busy, setBusy] = useState(false)
  const [templateBusy, setTemplateBusy] = useState(false)
  const [error, setError] = useState(null)
  const [result, setResult] = useState(null) // { imported, skipped, errors, skipErrors }

  const reset = () => {
    setFile(null)
    setSkipErrors(false)
    setError(null)
    setResult(null)
  }

  const close = () => {
    reset()
    onClose()
  }

  const template = async () => {
    setTemplateBusy(true)
    try {
      saveFile(await downloadImportTemplate(), 'mau-import-sach.xlsx')
    } catch (e) {
      message.error(await getBlobErrorMessage(e, 'Không tải được file mẫu'))
    } finally {
      setTemplateBusy(false)
    }
  }

  const beforeUpload = (f) => {
    const problem = validateImportFile(f)
    if (problem) {
      setError(problem)
      setFile(null)
    } else {
      setError(null)
      setFile(f)
    }
    return false // không tự upload
  }

  const submit = async () => {
    setBusy(true)
    setError(null)
    try {
      const data = await importBooks(file, skipErrors)
      setResult({ ...data, errors: data.errors ?? [], skipErrors })
      if ((data.imported ?? 0) > 0) onImported?.()
    } catch (e) {
      setError(await getBlobErrorMessage(e, 'Import thất bại, vui lòng thử lại'))
    } finally {
      setBusy(false)
    }
  }

  const noneImported = result && !result.skipErrors && result.errors.length > 0
  const errorTable = result?.errors.length > 0 && (
    <Table
      size="small"
      rowKey={(r, i) => `${r.row}-${i}`}
      columns={ERROR_COLUMNS}
      dataSource={result.errors}
      pagination={{ pageSize: 10, hideOnSinglePage: true }}
    />
  )

  return (
    <Modal
      title="Import sách từ Excel"
      open={open}
      onCancel={close}
      width={640}
      destroyOnHidden
      footer={
        result ? (
          <Space>
            <Button onClick={reset}>Import file khác</Button>
            <Button type="primary" onClick={close}>
              Đóng
            </Button>
          </Space>
        ) : (
          <Space>
            <Button onClick={close}>Hủy</Button>
            <Button type="primary" disabled={!file} loading={busy} onClick={submit}>
              Import
            </Button>
          </Space>
        )
      }
    >
      {result ? (
        noneImported ? (
          <Result
            status="warning"
            title="Chưa nhập dòng nào, sửa file rồi thử lại"
            subTitle={`File có ${result.errors.length} dòng lỗi.`}
            extra={errorTable}
          />
        ) : (
          <Result
            status={result.errors.length ? 'warning' : 'success'}
            title={`Đã nhập ${result.imported} dòng, bỏ qua ${result.skipped ?? result.errors.length} dòng`}
            extra={errorTable || undefined}
          />
        )
      ) : (
        <Space direction="vertical" size="middle" style={{ width: '100%' }}>
          <Button icon={<DownloadOutlined />} loading={templateBusy} onClick={template}>
            Tải file mẫu
          </Button>
          <Upload.Dragger
            accept=".xlsx"
            maxCount={1}
            beforeUpload={beforeUpload}
            fileList={file ? [{ uid: '-1', name: file.name, status: 'done' }] : []}
            onRemove={() => setFile(null)}
           
          >
            <p className="ant-upload-drag-icon">
              <InboxOutlined />
            </p>
            <p className="ant-upload-text">Kéo thả hoặc bấm để chọn file .xlsx</p>
            <p className="ant-upload-hint">Tối đa 5MB</p>
          </Upload.Dragger>
          <Checkbox checked={skipErrors} onChange={(e) => setSkipErrors(e.target.checked)}>
            Bỏ qua dòng lỗi
          </Checkbox>
          {error && <Alert type="error" showIcon message={error} />}
        </Space>
      )}
    </Modal>
  )
}
