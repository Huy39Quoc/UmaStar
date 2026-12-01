# UmaStar Frontend

Cross-Border Racehorse Transport System (`UmaStar`) — giao diện web xây dựng trên **Next.js 16.4.6** (App Router, Turbopack, Cache Components & Partial Prefetching), **React 19.3**, **Tailwind CSS v4**, **Zustand** và **Three.js / React Three Fiber**.

## Yêu cầu môi trường

- Node.js `>= 20.9.0`
- Backend Spring Boot chạy mặc định tại `http://localhost:8080/api/v1` (xem `../BE/UmaStar/AUTH_FRONTEND_GUIDE.md`)
- Nếu chưa bật Backend, đặt `NEXT_PUBLIC_USE_MOCK=true` trong `.env.local` để dùng mock data trong `const/`.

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

## Cấu trúc thư mục (Flat Root)

- `app/`: Next.js App Router (`(public)/`, `(auth)/`, `(app)/`, `error.tsx`, `global-error.tsx`, `not-found.tsx`).
- `api/`: Tầng HTTP client (`client.ts` với single-flight refresh lock + chuẩn hóa `ErrorResponse`, `auth.ts`, `files.ts`).
- `services/`: Tầng nghiệp vụ điều phối giữa `api/`, `stores/` và fallback mock `const/` (`auth.service.ts`, `file.service.ts`).
- `hooks/`: Custom React hooks dùng chung (`use-debounce.ts`, `use-disclosure.ts`, `use-reduced-motion.ts`).
- `stores/`: Zustand stores (`auth-store.ts`, `toast-store.ts`).
- `const/`: Dữ liệu mock cho các màn hình khi chưa kết nối Backend (`mock-*.ts`).
- `components/`: `ui/` (UI Primitives, `Table`, `DataTable`, `loading/*`), `layout/app-shell.tsx`, `auth/auth-guard.tsx`.
- `types/`: Định nghĩa TypeScript khớp DTO & enum của Backend (`api.ts`, `domain.ts`).
- `styles/`: Nguồn CSS tokens theo `../docs/DESIGN.md` & `../docs/v3/README.md` (`tokens.css`).
- `lib/`: Cấu hình & tiện ích thuần (`config.ts`, `format.ts`, `navigation.ts`, `utils.ts`, `three/token-adapter.ts`).

## Ghi chú cho AI Agent & Developer

Đọc `AGENTS.md` và tra cứu tài liệu Next.js khớp phiên bản tại `node_modules/next/dist/docs/` trước khi sử dụng API mới của Next.js.
