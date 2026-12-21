# UmaStar Frontend & UI Engineering Standards

Các quy chuẩn dưới đây được đúc kết trong quá trình xây dựng và rà soát giao diện UmaStar. Mọi AI agent khi làm việc trong `frontend/` cần tuân thủ xuyên suốt:

## 1. Giao diện sạch & Nội dung hướng người dùng cuối
- **Không lộ thuật ngữ kỹ thuật ra UI công khai:** Tuyệt đối không đưa tên cơ chế nội bộ, thư viện hay ghi chú dành cho lập trình viên (ví dụ: *Stateless JWT*, *Refresh Token Rotation*, *Zustand Session Store*, *Three.js*, *Mock data*...) lên màn hình người dùng (`/`, `/login`, `/register`, `/dashboard`...).
- **Tối giản nút bấm & thành phần trang trí:** Loại bỏ các nút trùng lặp chức năng (ví dụ: chỉ giữ 1 nút hành động chính rõ ràng trên header), không gắn công tắc chuyển chế độ hay thanh tiến độ/thanh cuộn rườm rà làm rối bố cục.
- **Nhất quán ngôn ngữ & phong cách:** Nội dung hiển thị dùng tiếng Việt tự nhiên; chỉ giữ slogan thương hiệu tiếng Anh (`Beyond borders. With care.`) khi người dùng xác nhận giữ. Nét đồ họa vector trên nền tối (`#080D16`) ưu tiên phong cách **viền mảnh màu champagne (`#C9B79C`)** đồng bộ với logo `UmaStar.` thay vì tô đặc nặng nề.

## 2. Media, Bản đồ Việt Nam & Trạng thái tải trang
- **Media điện ảnh chất lượng cao:** Ưu tiên video/ảnh thật qua CDN (Cloudinary tối ưu `f_auto,q_auto:best`) thay cho hình vẽ SVG minh họa thô; cập nhật URL mặc định trong `frontend/lib/config.ts` song song với `frontend/.env.example` (lưu ý Next.js không tự nạp biến từ `.env.example`).
- **Chống nháy khung nền cũ khi tải trang:** Không để SVG/ảnh minh họa tạm lóe lên trước khi video chạy; dùng màn hình preloader toàn trang và chỉ mở trang khi video sẵn sàng (`readyState >= 2`, `onLoadedData` / `onCanPlay`, kèm timeout an toàn tránh treo trang).
- **Bản đồ & chủ quyền Việt Nam:** Mọi bản đồ / quả địa cầu hiển thị Việt Nam **bắt buộc thể hiện đầy đủ cả hai quần đảo Hoàng Sa và Trường Sa** cùng đất liền Việt Nam; ưu tiên các tuyến kết nối xuất phát hoặc đi qua Việt Nam.

## 3. An toàn WebGL / Three.js
- **Kiểm tra WebGL trước khi khởi tạo renderer:** Luôn gọi `canvas.getContext("webgl2" | "webgl")` và kiểm tra `!gl.isContextLost()` trước khi tạo `new THREE.WebGLRenderer({ canvas, context: gl })` để tránh `THREE` bắn `console.error` kích hoạt lỗi đỏ Next.js Dev Overlay khi Chrome chặn/mất context.
- **Tách riêng canvas fallback 2D:** Không gọi `getContext("2d")` lên cùng `<canvas>` đã từng gắn WebGL; dùng 2 thẻ `<canvas>` độc lập để fallback mượt cả lúc khởi tạo lẫn khi mất context giữa chừng.

## 4. Kiến trúc tách file đúng trách nhiệm & Dọn code
- **Mỗi file component chỉ chứa tối đa 1 React component, interface tách riêng:** Không gộp quá 1 React component vào chung một file (kể cả component phụ nội bộ); không khai báo `interface` hay kiểu props inline trong file component mới — tách toàn bộ sang `frontend/interfaces/`.
- **Trang đặt ở `app/**/page.tsx`, CSS riêng theo route đặt cạnh route:** Nếu một file là cả một trang (page), viết trực tiếp trong `app/**/page.tsx` (thêm `"use client";` khi cần) chứ không tạo file wrapper riêng trong `components/` rồi gọi lại ở `page.tsx`. CSS riêng của từng trang/route (như `landing.css`) đặt cạnh route trong `app/(public)/` (hoặc thư mục route tương ứng), không đặt trong `components/` và không nhồi vào `globals.css`.
- **Không dồn nhiều trách nhiệm vào 1 file lớn:**
  - Logic dựng cảnh Three.js, shader, texture, dựng hình 3D đặt trong `frontend/lib/three/*`; component React trong `components/landing/*` chỉ điều phối lifecycle, scroll và UI.
  - Dữ liệu tọa độ/bản đồ dung lượng lớn (`const/globe-geo.ts`) tách riêng khỏi file text UI (`const/landing-data.ts`).
  - Các thành phần dùng lặp (`CloudinaryVideo`, `FramedStageVideo`, class CSS `.uma-media-*`) phải gom chung, không copy-paste JSX/CSS.
- **Dọn sạch mã thừa ngay sau khi đổi thiết kế:** Xóa ngay prop, trường dữ liệu trong `const/`, component, và CSS rule không còn được tham chiếu trước khi kiểm tra cuối.
- **Xác minh bắt buộc sau mọi chỉnh sửa code:** Luôn chạy `npx tsc --noEmit`, `npm run lint` và `npm run build` trong `frontend/` (cộng thêm đọc `node_modules/next/dist/docs/` khi cần kiểm tra API Next.js mới) và chỉ báo hoàn thành khi cả 3 đạt 0 lỗi.
