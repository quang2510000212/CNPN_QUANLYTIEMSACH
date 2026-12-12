# Frontend - Thư viện RBAC

ReactJS + Vite, Ant Design (locale vi_VN), React Router, Axios, keycloak-js.

## Chạy

```bash
cp .env.example .env.local   # chỉnh nếu cần
npm install
npm run dev                  # http://localhost:5173
npm run lint
npm test                     # vitest
npm run build
```

## Biến môi trường

| Biến | Mặc định |
| --- | --- |
| `VITE_API_URL` | `http://localhost:8081` |
| `VITE_KEYCLOAK_URL` | `http://localhost:8080` |
| `VITE_KEYCLOAK_REALM` | `thu-vien` |
| `VITE_KEYCLOAK_CLIENT_ID` | `thuvien-frontend` |

## Cấu trúc `src/`

- `api/` axios client
- `layout/` khung Sider + Header + Content, cấu hình menu
- `pages/` các trang (hiện là placeholder)
- `routes/` định nghĩa route
