# Backend còn thiếu cho màn Điều phối viên

Frontend đang chạy các phần này bằng dữ liệu mẫu (`NEXT_PUBLIC_USE_MOCK=true`).

| Cần | Hiện tại | Màn dùng |
|---|---|---|
| `GET /trips?page&size`: chuyến của điều phối viên, trả dạng `Trip` trong `types/trip.ts` | Không có | Đơn chờ lập chuyến, Danh sách chuyến |
| `GET /trips/{id}`: kèm `confirmed`, `flightNumber`, phương tiện, điểm dừng, phân công | Chỉ có `/trips/{id}/tracking`, thiếu các trường này | Lập kế hoạch chuyến |
| Danh sách tài xế / nhân viên đi kèm cho `FLEET_COORDINATOR` | `GET /users` chỉ Manager gọi được | Phân công |
| `GET /orders` chỉ trả đơn được giao cho điều phối viên (hoặc có tham số lọc) | Trả mọi đơn, `OrderSummaryResponse` không có `coordinator`; frontend phải mở từng đơn để lọc | Tổng quan, Đơn chờ lập chuyến, Danh sách chuyến |
| Cho `FLEET_COORDINATOR` đọc `GET /orders/{id}/documents` | 403, frontend ẩn số giấy tờ | Đơn chờ lập chuyến |
| Cho `FLEET_COORDINATOR` đọc giống, cân nặng ngựa | `/horses` 403, frontend ẩn | Chi tiết đơn |
| Dời lịch cả chặng trong một lần gọi | `PUT /trips/{id}` từ chối khi điểm dừng nằm ngoài lịch mới; frontend phải nới lịch, dời điểm dừng rồi chốt lịch (3 lần gọi), và không dời được chặng đã quá giờ đi | Lập kế hoạch chuyến |
| Xác nhận lại luật hải quan | Đơn quốc tế bắt **mọi** chặng có điểm hải quan, kể cả chặng xe tải nội địa sau khi hạ cánh | Lập kế hoạch chuyến |
