# UmaStar Frontend & UI Engineering Standards

Các quy chuẩn dưới đây được đúc kết trong quá trình xây dựng và rà soát giao diện UmaStar. Mọi AI agent khi làm việc trong `frontend/` cần tuân thủ xuyên suốt:

## 1. Giao diện sạch & Nội dung hướng người dùng cuối
- **Không lộ thuật ngữ kỹ thuật ra UI công khai:** Tuyệt đối không đưa tên cơ chế nội bộ, thư viện hay ghi chú dành cho lập trình viên (ví dụ: *Stateless JWT*, *Refresh Token Rotation*, *Zustand Session Store*, *Three.js*, *Mock data*...) lên màn hình người dùng (`/`, `/login`, `/register`, `/dashboard`...).
- **Tối giản nút bấm & thành phần trang trí:** Loại bỏ các nút trùng lặp chức năng (ví dụ: chỉ giữ 1 nút hành động chính rõ ràng trên header), không gắn công tắc chuyển chế độ hay thanh tiến độ/thanh cuộn rườm rà làm rối bố cục.
- **Không làm ô chứa chữ giải thích:** không thêm khung ghi chú, hướng dẫn, mô tả quy trình ("Sau khi bấm X, hệ thống sẽ...", "Bước tiếp theo..."). Màn chỉ có dữ liệu, ô nhập và nút; nhãn và tên nút phải tự nói rõ. Lỗi, trạng thái trống và xác nhận trước thao tác nguy hiểm thì vẫn hiển thị. Quy tắc này thắng cả khi Figma có vẽ ô giải thích.
- **Chỉ hỏi khi cần:** ô nhập chỉ phục vụ một hành động (lý do từ chối, lý do hủy...) không đặt sẵn trên màn; bấm nút hành động mới mở hộp thoại để nhập và xác nhận.
- **Nhất quán ngôn ngữ & phong cách:** Nội dung hiển thị dùng tiếng Việt tự nhiên; chỉ giữ slogan thương hiệu tiếng Anh (`Beyond borders. With care.`) khi người dùng xác nhận giữ. Nét đồ họa vector trên nền tối (`#080D16`) ưu tiên phong cách **viền mảnh màu champagne (`#C9B79C`)** đồng bộ với logo `UmaStar.` thay vì tô đặc nặng nề.

## 2. Media, Bản đồ Việt Nam & Trạng thái tải trang
- **Media điện ảnh chất lượng cao:** Ưu tiên video/ảnh thật qua CDN (Cloudinary tối ưu `f_auto,q_auto:best`) thay cho hình vẽ SVG minh họa thô; cập nhật URL mặc định trong `frontend/lib/config.ts` song song với `frontend/.env.example` (lưu ý Next.js không tự nạp biến từ `.env.example`).
- **Chống nháy khung nền cũ khi tải trang:** Không để SVG/ảnh minh họa tạm lóe lên trước khi video chạy; dùng màn hình preloader toàn trang và chỉ mở trang khi video sẵn sàng (`readyState >= 2`, `onLoadedData` / `onCanPlay`, kèm timeout an toàn tránh treo trang).
- **Bản đồ & chủ quyền Việt Nam:** Mọi bản đồ / quả địa cầu hiển thị Việt Nam **bắt buộc thể hiện đầy đủ cả hai quần đảo Hoàng Sa và Trường Sa** cùng đất liền Việt Nam; ưu tiên các tuyến kết nối xuất phát hoặc đi qua Việt Nam.

- **Bản đồ trong màn vận hành** dùng `components/maps/route-map.tsx` (Leaflet, style `osm-bright` mặc định của Geoapify, khóa `NEXT_PUBLIC_GEOAPIFY_KEY`; thiếu khóa thì dùng OpenFreeMap). Người dùng chọn nền mặc định, không lọc. Chuyến xe tải tìm đường bằng `lib/geoapify.ts`, chặng bay giữ đường thẳng. Không tự vẽ bản đồ bằng SVG.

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

## 5. Màn quản trị không cuộn cả trang
- **Áp dụng cho Manager, Chuyên viên, Điều phối (`StaffShell`), từ màn hình `lg` trở lên:** khung ứng dụng cao đúng bằng cửa sổ trình duyệt, **trang web không được cuộn**. Ảnh nền, khung và thanh bên đứng yên; nội dung dài chỉ cuộn **bên trong vùng nội dung** của khung.
- Khi thêm màn mới: không dùng `min-h-screen` / `h-screen` bên trong vùng nội dung, không dùng `window.scrollTo`. Hộp thoại, ngăn kéo vẫn đưa ra `document.body`.
- Không áp dụng cho Khách hàng, trang giới thiệu, đăng nhập và điện thoại (các màn này cuộn trang bình thường). Khi in phải ra đủ nội dung (`print:`).

## 6. Màn danh sách dạng bảng
- Màn kiểu danh sách từ `lg` **vừa khít khung, không cuộn cả màn**. Thẻ bảng ở mọi màn **cao bằng nhau** (ít dòng thì để trống); tiêu đề, bộ lọc, hàng tên cột và phân trang luôn nhìn thấy, chỉ các dòng cuộn khi không đủ chỗ.
- **Bắt buộc dùng component chung, không tự dựng lại:** `LIST_PAGE` (khung), `StaffHeader` (tiêu đề), `FilterBar` + `FilterSelect` (tìm, lọc; tab đặt trong `FilterBar`), `ListTable` (bảng, đã gồm `Pagination`).
- Sắp xếp khai ngay trên cột của `ListTable` (`sortValue` cho bảng đủ dữ liệu, `sortKey` + `serverSort` cho dữ liệu phân trang từ máy chủ, chỉ những trường backend cho phép). Không tự làm nút sắp xếp riêng ở trang.
- Mô tả dưới tiêu đề giữ ngắn để nằm một dòng, nếu không các bảng sẽ lệch chiều cao.

## 7. Figma là chuẩn, và cách kiểm tra giao diện
- **Code theo Figma, không tự suy ra màn hình từ DTO của backend.** File `KZYnel5MBMEK6j1ijsvDh2`. Với từng màn: đọc đúng node Figma, code theo nó, chụp màn web so với Figma, liệt kê chỗ còn khác. Màn nào chưa so thì nói rõ là chưa so.
- Yêu cầu của người dùng khác Figma (như mục 5, 6) thì theo người dùng và cập nhật `DESIGN.md`.
- **Phạm vi web:** Manager, Chuyên viên, Điều phối, Khách hàng. Driver và Escort là app React Native riêng, không làm trong `frontend/`.
- **Sửa bố cục xong phải nhìn lại trên trình duyệt** ở khoảng 1536×800: ảnh chụp đủ lớn để thấy lỗi (dải nền lạ, lệch cột, bị cắt), và đo `scrollHeight` so với `clientHeight` khi liên quan đến cuộn. Build qua chưa có nghĩa giao diện đúng.

## 8. Cách làm việc với người dùng
- Trả lời bằng **tiếng Việt**, ngắn, dễ hiểu; người dùng là frontend developer của dự án.
- Người dùng chuyển sang màn mới: **nói màn đó để làm gì** (theo backend), chỉ ra chỗ chưa ổn, đề xuất, rồi **đợi duyệt** mới sửa. Đã duyệt thì làm hết đề xuất.
- Làm xong phải tự bấm thử trên trình duyệt, nói rõ cái gì chưa thử (nhất là backend thật).
- Chỉ **commit, push** khi người dùng bảo.
- Cần khóa API, thẻ thanh toán hay đăng ký tài khoản: người dùng tự làm, khóa để trong `.env`, không dán vào chat.

## 9. Quy tắc thao tác đã chốt
- Thêm và sửa dùng **hộp thoại**, không làm trang riêng.
- Vô hiệu hóa, khóa, tạm ẩn, từ chối, hủy: **hỏi xác nhận** trước (lý do bắt buộc thì nhập trong hộp thoại đó).
- Nhãn loại có icon thì đặt icon **trước** chữ.
- Bảng dùng `ListTable`: đã có sắp xếp, nút Làm mới (bỏ luôn sắp xếp) và khung xương khi tải.
- Lọc, đếm và sắp xếp phải đúng trên **toàn bộ** dữ liệu, không chỉ trang đang xem. Tiền khác loại không cộng chung.
