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
