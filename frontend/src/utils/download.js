/** Lấy tên file từ header Content-Disposition (hỗ trợ filename*=UTF-8''... và filename="..."). */
export function filenameFromDisposition(disposition) {
  if (!disposition) return null
  const star = /filename\*\s*=\s*(?:UTF-8'')?([^;]+)/i.exec(disposition)
  if (star) {
    try {
      return decodeURIComponent(star[1].trim().replace(/^"|"$/g, ''))
    } catch {
      // bỏ qua, thử dạng filename thường
    }
  }
  const plain = /filename\s*=\s*"?([^";]+)"?/i.exec(disposition)
  return plain ? plain[1].trim() : null
}

/**
 * Lưu file tải về. `result` là Blob hoặc phản hồi axios (responseType: 'blob');
 * tên file lấy từ Content-Disposition, không có thì dùng `fallbackName`.
 */
export function saveFile(result, fallbackName = 'tai-xuong') {
  const isBlob = typeof Blob !== 'undefined' && result instanceof Blob
  const blob = isBlob ? result : result?.data
  const headers = isBlob ? {} : (result?.headers ?? {})
  const disposition = headers['content-disposition'] ?? headers.get?.('content-disposition')
  const filename = filenameFromDisposition(disposition) || fallbackName
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 10000)
  return filename
}

function readText(blob) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result))
    reader.onerror = () => reject(reader.error)
    reader.readAsText(blob)
  })
}

/** Lấy thông điệp lỗi từ lỗi axios; nếu body lỗi là Blob (responseType 'blob') thì đọc JSON để lấy `message`. */
export async function getBlobErrorMessage(error, fallback = 'Đã xảy ra lỗi, vui lòng thử lại') {
  const data = error?.response?.data
  if (typeof Blob !== 'undefined' && data instanceof Blob) {
    try {
      return JSON.parse(await readText(data)).message || fallback
    } catch {
      return fallback
    }
  }
  return data?.message || fallback
}
