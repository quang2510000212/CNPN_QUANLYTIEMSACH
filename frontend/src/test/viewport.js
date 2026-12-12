// antd (Sider/Grid responsive) cần matchMedia, jsdom không có sẵn. Mô phỏng theo window.innerWidth
// (mặc định 1280px = màn hình desktop); test responsive đổi kích thước bằng setViewportWidth().
const mediaQueries = new Set()
const matchesQuery = (query) => {
  const width = window.innerWidth
  const min = /\(min-width:\s*([\d.]+)px\)/.exec(query)
  const max = /\(max-width:\s*([\d.]+)px\)/.exec(query)
  return (!min || width >= Number(min[1])) && (!max || width <= Number(max[1]))
}
window.innerWidth = 1280
window.matchMedia = (query) => {
  const listeners = new Set()
  const mql = {
    media: query,
    onchange: null,
    get matches() {
      return matchesQuery(query)
    },
    addListener: (fn) => listeners.add(fn),
    removeListener: (fn) => listeners.delete(fn),
    addEventListener: (_type, fn) => listeners.add(fn),
    removeEventListener: (_type, fn) => listeners.delete(fn),
    dispatchEvent: () => false,
    _notify: () => listeners.forEach((fn) => fn({ matches: matchesQuery(query), media: query })),
  }
  mediaQueries.add(mql)
  return mql
}

/** Đổi chiều rộng viewport giả lập và báo cho các matchMedia đang lắng nghe (gọi trong act nếu cần). */
export function setViewportWidth(width) {
  window.innerWidth = width
  mediaQueries.forEach((mql) => mql._notify())
}
