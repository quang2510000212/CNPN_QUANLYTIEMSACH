import { Grid } from 'antd'

/** true khi chiều rộng < 992px (dưới breakpoint lg): dùng Drawer menu, header gọn. */
export function useIsMobile() {
  const screens = Grid.useBreakpoint()
  return screens.lg === false
}

/** true khi chiều rộng < 576px (dưới breakpoint sm): Drawer/Modal rộng 100%. */
export function useIsXs() {
  const screens = Grid.useBreakpoint()
  return screens.sm === false
}

/** Chiều rộng cho Drawer/Modal: kích thước desktop, hoặc '100%' khi màn hình < 576px. */
export function useOverlayWidth(desktopWidth) {
  return useIsXs() ? '100%' : desktopWidth
}
