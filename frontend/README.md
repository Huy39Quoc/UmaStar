# UmaStar Frontend

Cross-Border Racehorse Transport System (`UmaStar`) — giao diện web xây dựng trên **Next.js 16.4.6** (App Router, Turbopack, Cache Components & Partial Prefetching), **React 19.3**, **Tailwind CSS v4**, **Zustand** và **Three.js / React Three Fiber**.

## Yêu cầu môi trường

- Node.js `>= 20.9.0`
- Backend Spring Boot chạy mặc định tại `http://localhost:8080/api/v1` (xem `../BE/UmaStar/AUTH_FRONTEND_GUIDE.md`)

## Cài đặt & Chạy local

```bash
cp .env.example .env.local
npm install
npm run dev
```

Mở `http://localhost:3000`.

### Kiểm tra chất lượng code

```bash
npx next typegen
npx tsc --noEmit
npm run lint
npm run build
```

## Cấu trúc thư mục

- `app/(public)/`: Trang công khai (`/`) dùng theme `[data-theme="cinematic"]` (Obsidian / Champagne).
- `app/(auth)/`: Cụm xác thực (`/login`, `/register`, `/forgot-password`, `/reset-password`).
- `app/(app)/`: Khu vực vận hành đã đăng nhập (`AuthGuard` + `AppShell`, `/dashboard`, `/profile`).
- `components/ui/`: Bộ UI Primitives dùng chung (`Button`, `Card`, `Input`, `Select`, `Textarea`, `StatusBadge`, `EmptyState`, `Modal`, `ConfirmDialog`, `Toaster`, `Table`, `DataTable`, `loading/*`).
- `lib/stores/`: Zustand stores (`auth-store.ts` quản lý JWT + Refresh Token, `toast-store.ts`).
- `lib/api/`: `client.ts` (single-flight refresh lock + chuẩn hóa `ErrorResponse`), `auth.ts`, `files.ts`.
- `lib/three/`: `token-adapter.ts` đọc CSS custom properties cho Three.js.
- `styles/tokens.css`: Nguồn CSS tokens theo `../docs/DESIGN.md` & `../docs/v3/README.md`.
- `types/`: Định nghĩa TypeScript khớp DTO & enum của Backend (`api.ts`, `domain.ts`).

## Ghi chú cho AI Agent & Developer

Đọc `AGENTS.md` và tra cứu tài liệu Next.js khớp phiên bản tại `node_modules/next/dist/docs/` trước khi sử dụng API mới của Next.js.
