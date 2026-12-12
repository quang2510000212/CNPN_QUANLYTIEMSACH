import '@testing-library/jest-dom/vitest'

// antd (responsive Sider/Grid) cần matchMedia, jsdom không có sẵn.
if (!window.matchMedia) {
  window.matchMedia = (query) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: () => {},
    removeListener: () => {},
    addEventListener: () => {},
    removeEventListener: () => {},
    dispatchEvent: () => false,
  })
}

// antd (Table, Tabs, Modal...) dùng ResizeObserver, jsdom không có sẵn.
if (!window.ResizeObserver) {
  window.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
}
