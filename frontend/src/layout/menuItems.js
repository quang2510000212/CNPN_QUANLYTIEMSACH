// Cấu hình menu bên trái. `perm` (nếu có) là mã quyền cần có để thấy mục này (KAN-93).
export const MENU_ITEMS = [
  { key: '/', label: 'Trang chủ', icon: 'home' },
  { key: '/sach', label: 'Quản lý sách', icon: 'book', perm: 'BOOK_VIEW' },
  { key: '/doc-gia', label: 'Độc giả', icon: 'team', perm: 'READER_VIEW' },
  { key: '/muon-tra', label: 'Mượn trả', icon: 'swap', perm: 'LOAN_CREATE' },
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
export function filterMenuByPermission(items, hasPermission) {
  return items.flatMap((item) => {
    if (item.perm && !hasPermission(item.perm)) return []
    if (!item.children) return [item]
    const children = filterMenuByPermission(item.children, hasPermission)
    return children.length ? [{ ...item, children }] : []
  })
}
