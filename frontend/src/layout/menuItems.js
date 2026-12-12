// Cấu hình menu bên trái. `perm` (nếu có) là mã quyền cần có để thấy mục này (KAN-93).
export const MENU_ITEMS = [
  { key: '/', label: 'Trang chủ', icon: 'home' },
  { key: '/tra-cuu', label: 'Tra cứu sách', icon: 'search' },
  { key: '/sach', label: 'Quản lý sách', icon: 'book', perm: 'BOOK_VIEW' },
  { key: '/danh-muc', label: 'Danh mục', icon: 'tags', perm: 'BOOK_MANAGE' },
  { key: '/doc-gia', label: 'Độc giả', icon: 'team', perm: 'READER_VIEW' },
  { key: '/ca-nhan', label: 'Cá nhân', icon: 'user', requiresReader: true },
  {
    key: '/muon-tra',
    label: 'Mượn trả',
    icon: 'swap',
    children: [
      { key: '/muon-tra/muon', label: 'Lập phiếu', perm: 'LOAN_CREATE' },
      { key: '/muon-tra/tra', label: 'Trả sách', perm: 'LOAN_RETURN' },
      { key: '/muon-tra/phieu', label: 'Phiếu & đặt trước', perm: 'LOAN_CREATE' },
      { key: '/phat', label: 'Khoản phạt', perm: 'FINE_MANAGE' },
    ],
  },
  { key: '/bao-cao', label: 'Báo cáo', icon: 'chart', perm: 'REPORT_VIEW' },
  {
    key: '/quan-tri',
    label: 'Quản trị',
    icon: 'setting',
    children: [
      { key: '/quan-tri/vai-tro', label: 'Vai trò & quyền', perm: 'ROLE_MANAGE' },
      { key: '/quan-tri/nguoi-dung', label: 'Người dùng', perm: 'USER_MANAGE' },
      { key: '/quan-tri/nhat-ky', label: 'Nhật ký', perm: 'AUDIT_VIEW' },
    ],
  },
]

/** Lọc menu theo quyền; nhóm không còn mục con nào thì bị ẩn. */
export function filterMenuByPermission(items, hasPermission, user = null) {
  return items.flatMap((item) => {
    if (item.perm && !hasPermission(item.perm)) return []
    if (item.requiresReader && !user?.readerId) return [] // chỉ người có hồ sơ độc giả
    if (!item.children) return [item]
    const children = filterMenuByPermission(item.children, hasPermission, user)
    return children.length ? [{ ...item, children }] : []
  })
}
