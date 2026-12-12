/** Gom quyền theo module thành các hàng: hàng tiêu đề nhóm + các hàng quyền. */
export function buildRows(permissions) {
  const modules = []
  const byModule = new Map()
  permissions.forEach((p) => {
    if (!byModule.has(p.module)) {
      byModule.set(p.module, [])
      modules.push(p.module)
    }
    byModule.get(p.module).push(p)
  })
  return modules.flatMap((module) => [
    { key: `module:${module}`, group: true, module },
    ...byModule.get(module).map((p) => ({ key: p.code, ...p })),
  ])
}
