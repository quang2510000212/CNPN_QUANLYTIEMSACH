# Frontend - Thư viện RBAC

ReactJS + Vite, Ant Design (locale vi_VN), React Router, Axios, keycloak-js.

## Chạy

```bash
cp .env.example .env.local   # chỉnh nếu cần
npm install
npm run dev                  # http://localhost:5173
npm run lint
npm test                     # vitest
npm run test:coverage        # báo cáo coverage ở coverage/ (ngưỡng 70% dòng cho auth, api, utils, hooks)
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
- `pages/` các trang theo chức năng
- `components/` thành phần dùng chung (PageState, ErrorAlert, StatusTags)
- `hooks/` hook dùng chung (useAsync, useResponsive)
- `routes/` định nghĩa route

## Build và triển khai

Biến `VITE_*` được nhúng vào bundle **lúc build**, nên đổi giá trị thì phải build lại.

### Docker (VPS)

`Dockerfile` nhiều giai đoạn: `node:20-alpine` build, `nginx:1.27-alpine` phục vụ ở cổng 80 (`nginx.conf`: fallback SPA, cache file tĩnh, gzip).

```bash
docker build -t thuvien-frontend \
  --build-arg VITE_API_URL=https://api.example.com \
  --build-arg VITE_KEYCLOAK_URL=https://auth.example.com \
  --build-arg VITE_KEYCLOAK_REALM=thu-vien \
  --build-arg VITE_KEYCLOAK_CLIENT_ID=thuvien-frontend \
  .
docker run --rm -p 3000:80 thuvien-frontend   # http://localhost:3000
```

Khi chạy cả hệ thống, dùng `infra/docker-compose.prod.yml` (service `frontend` đã truyền sẵn các build-arg từ `API_PUBLIC_URL`, `KEYCLOAK_PUBLIC_URL`); xem `docs/trien-khai.md`.

### Vercel

Import thư mục `frontend` làm project (Framework: Vite). `vercel.json` đã có build `npm run build`, output `dist` và rewrite mọi đường dẫn về `index.html`. Đặt 4 biến `VITE_*` trong Project Settings > Environment Variables, và thêm URL Vercel vào `redirectUris`/`webOrigins` của client `thuvien-frontend` trong Keycloak cùng `CORS_ORIGINS` của backend.

### Netlify (tương tự)

Build `npm run build`, publish `dist`, thêm rule `/* /index.html 200`.
