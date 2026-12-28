# Việc cần backend làm để nối với frontend

Cập nhật 28/12/2026, đối chiếu với code backend ở commit `a2aa04e`. Mọi đường dẫn đều có tiền tố `/api/v1`.

- **Mức 1:** thiếu thì màn không chạy được với dữ liệu thật.
- **Mức 2:** lỗi hoặc luật cần sửa, xác nhận.
- **Mức 3:** frontend đang làm vòng, chạy được nhưng chậm hoặc thiếu thông tin.

Mức 1 dùng bảng và DTO có sẵn, không cần thêm cột trong database.

## Mức 1: phải có trước

### 1.1. `GET /trips?page&size`

- **Quyền:** `FLEET_COORDINATOR`, chỉ trả chuyến thuộc đơn mình phụ trách (`order.coordinator`).
- **Trả về:** `PageResponse`, mỗi phần tử có dạng như mục 1.2. Gồm mọi trạng thái, kể cả `CANCELLED`. Frontend gọi `size=100`.
- **Hiện tại:** 404. Tổng quan, Đơn chờ lập chuyến, Danh sách chuyến và Lập kế hoạch của Điều phối đều cần API này.

### 1.2. `GET /trips/{id}`

- **Quyền:** như 1.1. Chuyến của người khác thì báo lỗi như các API chuyến hiện có.
- **Hiện tại:** chỉ có `/trips/{id}/tracking`, thiếu `confirmed`, `flightNumber`, `cancelReason`, phương tiện đầy đủ và phân công.

```json
{
  "id": "uuid",
  "orderId": "uuid",
  "orderCode": "ORD-20261228-HT2E95",
  "sequenceNo": 1,
  "flightNumber": "EK9",
  "plannedStart": "2026-12-28T10:33:00Z",
  "plannedEnd": "2026-12-29T22:31:00Z",
  "status": "PLANNED",
  "confirmed": true,
  "cancelReason": null,
  "vehicle": { "id": "uuid", "vehicleType": "AIR_STALL", "codeOrPlate": "STALL-01", "capacityHorses": 3, "carrierName": null, "status": "AVAILABLE" },
  "stops": [
    {
      "id": "uuid", "sequenceNo": 1, "stopType": "ORIGIN", "customTypeName": null, "locationName": "Hồ Chí Minh",
      "cityId": null, "cityName": null, "latitude": 10.8, "longitude": 106.6,
      "plannedArrival": "2026-12-28T10:33:00Z", "plannedDeparture": null,
      "actualArrival": null, "actualDeparture": null, "status": "PENDING"
    }
  ],
  "assignments": [
    { "id": "uuid", "userId": "uuid", "fullName": "Võ Khánh Linh", "phone": "+84901234505", "assignmentRole": "ESCORT", "assignedByName": "Lê Hoàng Nam", "assignedAt": "2026-12-28T09:00:00Z" }
  ]
}
```

`vehicle`, `stops`, `assignments` lần lượt là `TripVehicleResponse`, `TripStopResponse` (xếp theo `sequenceNo`), `TripAssignmentResponse` đã có sẵn.

### 1.3. Danh sách tài xế và nhân viên đi kèm cho Điều phối

- **Cần:** `FLEET_COORDINATOR` gọi được `GET /users?role=DRIVER&status=ACTIVE&page&size` và `role=ESCORT`. Nên chỉ cho Điều phối xem hai vai trò này.
- **Hiện tại:** 403, chỉ Manager gọi được. Không có danh sách thì không phân công được, nên cũng không xác nhận được chuyến.

## Mức 2: lỗi và luật cần xem lại

| # | Vấn đề | Đề nghị |
|---|---|---|
| 2.1 | `POST /trips/{id}/handover` chỉ nhận số điện thoại Việt Nam ở `receiverPhone`, nên bàn giao ở Dubai hay Paris bị 400 | Nhận số quốc tế |
| 2.2 | Cảnh báo `ROUTE_DEVIATION` đo tới đường thẳng nối các điểm dừng (ngưỡng 30 km). Xe tải đi theo đường thật nên dễ bị báo nhầm khi chuyến ít điểm dừng | Đo theo đường thật, hoặc nới ngưỡng cho đường bộ |
| 2.3 | Đơn quốc tế bắt **mọi** chặng có điểm `CUSTOMS`, kể cả chặng xe tải nội địa sau khi hạ cánh | Xác nhận lại luật: tính theo cả đơn hay từng chặng |
| 2.4 | Nội dung thông báo còn mã như `TRAFFIC_JAM`, `HANDLING` và giờ dạng `2027-01-02T02:00:00Z` | Viết tên tiếng Việt và giờ dễ đọc |

## Mức 3: nên có để nhanh và đủ thông tin

| # | Cần | Hiện tại | Màn dùng |
|---|---|---|---|
| 3.1 | `GET /orders` lọc được đơn giao cho điều phối viên, hoặc có `coordinator` trong `OrderSummaryResponse` | Trả mọi đơn, frontend phải mở từng đơn để lọc | Tổng quan, Đơn chờ lập chuyến, Danh sách chuyến (Điều phối) |
| 3.2 | Cho `FLEET_COORDINATOR` đọc `GET /orders/{id}/documents` | 403, frontend ẩn số giấy tờ | Đơn chờ lập chuyến, Lập kế hoạch |
| 3.3 | Cho `FLEET_COORDINATOR` đọc giống, cân nặng ngựa | `/horses` 403, frontend ẩn | Lập kế hoạch |
| 3.4 | Dời lịch cả chặng trong một lần gọi | `PUT /trips/{id}` từ chối khi điểm dừng nằm ngoài lịch mới. Frontend phải gọi 3 lần (nới lịch, dời điểm dừng, chốt lịch) và không dời được chặng đã quá giờ đi | Lập kế hoạch |
| 3.5 | `actualCost` trong `GET /orders/{id}` | Chỉ có trong phản hồi `PATCH /orders/{id}/final-cost`, mở lại màn thì ô chi phí trống | Bàn giao & Chốt chi phí (Manager) |
| 3.6 | Tên ngựa và số giấy tờ còn thiếu trong `OrderSummaryResponse` | Không có, frontend phải mở từng đơn và từng danh mục giấy tờ | Trang chủ, Chuyến đi (Khách hàng) |
| 3.7 | Ảnh của ngựa trong `HorseResponse` | Không có trường ảnh, frontend mượn ảnh trước chuyến của đơn gần nhất | Chuồng ngựa (Khách hàng) |
| 3.8 | Loại phương tiện trong `GET /orders/{id}/tracking` | Chỉ có biển số, frontend đoán đường bộ hay bay theo khoảng cách | Hành trình (Khách hàng) |
| 3.9 | Người duyệt đơn (`approvedByName`) trong `GET /orders/{id}` | Database có cột nhưng API không trả | Chi tiết đơn (Manager) |
| 3.10 | `LOGISTICS_MANAGER` xem được phân công và `flightNumber` của mọi chuyến (qua mục 1.1, 1.2, hoặc thêm vào `/orders/{id}/tracking`) | Không API nào trả cho Manager | Theo dõi hành trình (Manager) |

## Khi nối thật

- **Backend:** khai địa chỉ frontend trong `CORS_ALLOWED_ORIGINS`, ví dụ `http://localhost:3000`.
- **Frontend:** trong `frontend/.env`, đặt `NEXT_PUBLIC_USE_MOCK=false` và `NEXT_PUBLIC_API_BASE_URL` trỏ tới backend, rồi chạy lại.
| Chi phí phát sinh đã duyệt và lộ trình mới trong đơn của khách | Khách chỉ biết qua nội dung thông báo; `GET /route-changes` trả 403 cho `CUSTOMER` | Trang chuyến đi (Khách hàng) |
| Tên và số điện thoại người đi kèm trong `/orders/{id}/tracking` | Không có; khách chỉ thấy tên người ghi mốc | Trang chuyến đi (Khách hàng) |
