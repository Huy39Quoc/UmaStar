# Backend còn thiếu cho màn Điều phối viên

Frontend đang chạy các phần này bằng dữ liệu mẫu (`NEXT_PUBLIC_USE_MOCK=true`).

| Cần | Hiện tại | Màn dùng |
|---|---|---|
| `GET /trips?page&size`: chuyến của điều phối viên, trả dạng `Trip` trong `types/trip.ts` | Không có | Đơn chờ lập chuyến, Danh sách chuyến |
| `GET /trips/{id}`: kèm `confirmed`, `flightNumber`, phương tiện, điểm dừng, phân công | Chỉ có `/trips/{id}/tracking`, thiếu các trường này | Lập kế hoạch chuyến |
| Danh sách tài xế / nhân viên đi kèm cho `FLEET_COORDINATOR` | `GET /users` chỉ Manager gọi được | Phân công |
| Cho `FLEET_COORDINATOR` đọc `GET /orders/{id}/documents` | 403, frontend ẩn số giấy tờ | Đơn chờ lập chuyến |
| Cho `FLEET_COORDINATOR` đọc giống, cân nặng ngựa | `/horses` 403, frontend ẩn | Chi tiết đơn |
