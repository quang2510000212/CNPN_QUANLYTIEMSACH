import { useCallback, useEffect, useRef, useState } from 'react'
import { getErrorMessage } from '../api/errors.js'

const sameDeps = (a, b) => a.length === b.length && a.every((x, i) => Object.is(x, b[i]))

/**
 * Tải dữ liệu bất đồng bộ dùng chung cho các trang.
 *
 * - fn: hàm trả Promise (gọi lại mỗi khi deps đổi hoặc reload()).
 * - deps: danh sách phụ thuộc của fn (giống useEffect).
 * - options.initialData: giá trị data khi chưa có kết quả (mặc định null).
 * - options.errorMessage: thông báo mặc định khi lỗi không có message từ API.
 * - options.enabled: false thì không gọi fn (loading = false).
 *
 * Trả về { data, loading, error, reload, setData }. error là chuỗi hoặc null.
 * Khi tải lại, data cũ được giữ nguyên để bảng không bị nháy.
 * Không gọi setState đồng bộ trong effect: loading được suy ra bằng cách so khóa yêu cầu
 * hiện tại với khóa của kết quả đã nhận.
 */
export function useAsync(fn, deps = [], { initialData = null, errorMessage = 'Không tải được dữ liệu', enabled = true } = {}) {
  const [tick, setTick] = useState(0)
  const [result, setResult] = useState({ key: null, data: initialData, error: null })
  const fnRef = useRef(fn)
  const messageRef = useRef(errorMessage)

  useEffect(() => {
    fnRef.current = fn
    messageRef.current = errorMessage
  })

  // Khóa yêu cầu mới mỗi khi deps/enabled đổi hoặc gọi reload(). Cập nhật ngay trong lúc render
  // (mẫu "state suy ra từ props") để loading đúng ngay ở lần render đầu sau khi deps đổi.
  const [current, setCurrent] = useState(() => ({ deps, tick, enabled, key: enabled ? {} : null }))
  let active = current
  if (current.tick !== tick || current.enabled !== enabled || !sameDeps(current.deps, deps)) {
    active = { deps, tick, enabled, key: enabled ? {} : null }
    setCurrent(active)
  }
  const key = active.key

  useEffect(() => {
    if (!key) return undefined
    let cancelled = false
    let request
    try {
      request = Promise.resolve(fnRef.current())
    } catch (e) {
      request = Promise.reject(e)
    }
    request.then(
      (data) => {
        if (!cancelled) setResult({ key, data, error: null })
      },
      (e) => {
        if (!cancelled) {
          setResult((prev) => ({ key, data: prev.data, error: getErrorMessage(e, messageRef.current), raw: e }))
        }
      },
    )
    return () => {
      cancelled = true
    }
  }, [key])

  const reload = useCallback(() => setTick((t) => t + 1), [])
  const setData = useCallback(
    (updater) =>
      setResult((prev) => ({ ...prev, data: typeof updater === 'function' ? updater(prev.data) : updater })),
    [],
  )

  const settled = key === null || result.key === key
  return {
    data: result.data,
    loading: key !== null && !settled,
    error: settled ? result.error : null,
    rawError: settled ? result.raw : undefined,
    reload,
    setData,
  }
}

export default useAsync
