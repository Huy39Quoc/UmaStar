# UmaStar Backend — Roadmap & Checklist Chức năng

Tài liệu theo dõi tiến độ triển khai Backend theo thứ tự ưu tiên **P0 → P10**.
- Đánh dấu `[x]` vào ô **Done** khi chức năng đã code + test xong.
- Chạy `java scripts/SyncDocs.java` để tự động cập nhật bảng thống kê tiến độ và danh sách API/Service/Repository thực tế ở cuối file.

---

## Chuẩn bị nền tảng (Pre-P0)
| Done | Hạng mục | Chi tiết / Ghi chú |
|---|---|---|
| [x] | Đồng bộ package & cấu hình Postgres + Swagger | `umastar.*`, PostgreSQL (`umastar_db`), SpringDoc `3.2.1` |
| [x] | Cấu hình `.env` & `.env.example` không hardcode | `spring.config.import=optional:file:.env[.properties]` |
| [x] | Bổ sung Optimistic Locking & field còn thiếu trên Entity | `@Version` (`TransportOrder`, `Trip`, `Vehicle`, `LegalDocument`), `Trip.confirmed`/`confirmedAt`, `HorseConditionLog.photoUrls` & `stage` (`HorseConditionStage`), `OrderHorse.preTransportPhotoUrls`/`preTransportNote`, `TransportOrder.specialist`/`coordinator`/`assignedAt`, `AssignmentRole` (`DRIVER`, `ESCORT`) |
| [x] | Thêm `spring-boot-starter-security` + thư viện JWT vào `pom.xml` | Khai báo thêm `JWT_SECRET`, `JWT_ACCESS_EXP_MS`, `JWT_REFRESH_EXP_MS`, `UPLOAD_DIR`, `MAX_FILE_SIZE`, `MAX_REQUEST_SIZE`, `STORAGE_PROVIDER`, `CLOUDINARY_*` trong `.env` & `.env.example` |

---

## P0 — Nền tảng chung, Auth & Tài khoản
> Mục tiêu: Mọi API dùng `/api/v1`, chuẩn JSON lỗi thống nhất, JWT stateless, `@PreAuthorize`, upload file cơ bản.

| Done | Chức năng / Thành phần | API / Vị trí | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | Chuẩn hóa Response lỗi & Phân trang | `dto/response`, `GlobalExceptionHandler`, `PageableFactory` | Hệ thống | Trả `{timestamp, status, code, error, message, path, errors{field}}` cho 400, 401, 403, 404, 405, 409, 413, 415, 422, 423; phân trang `page, size (max 100), sort` |
| [x] | Hạ tầng Upload File (Local) | `service/FileStorageService` + `service/impl/LocalFileStorageServiceImpl` | Hệ thống | Lưu local theo `UPLOAD_DIR`, whitelist đuôi & MIME + magic bytes, giới hạn dung lượng, đổi tên UUID |
| [x] | Tích hợp Cloudinary lưu ảnh & API Upload | `CloudinaryFileStorageServiceImpl`, `POST /api/v1/files/upload` | Đã đăng nhập | Upload ảnh (và file) lên Cloudinary qua `CLOUDINARY_*` khi `STORAGE_PROVIDER=cloudinary`, trả về `secure_url` lưu vào `file_url`/`photo_url`; kiểm tra định dạng & dung lượng |
| [x] | Cấu hình Security, CORS, JWT Filter & Swagger Bearer | `SecurityConfig`, `CorsConfig`, `JwtAuthenticationFilter`, `JwtService`, `OpenApiConfig` | Hệ thống | Stateless, BCrypt, CORS theo `CORS_ALLOWED_ORIGINS`, trả JSON 401/403, `permitAll` cho `/api/v1/auth/**` (trừ `/logout-all`, `/change-password`) & Swagger UI |
| [x] | Seed tài khoản mẫu theo từng Role | `DataSeeder`, `SeedProperties` | Hệ thống | Tạo sẵn tài khoản cho từng `Role` cấu hình trong `.env` (kèm `Customer` profile cho `CUSTOMER`) nếu DB chưa có |
| [x] | Đăng ký khách hàng | `POST /api/v1/auth/register` | Công khai | Email lowercase, unique, ≤ 150 ký tự; mật khẩu 8–72 ký tự (hoa, thường, số); phone VN `(0\|84\|+84)[35789][0-9]{8}`; tạo `User(CUSTOMER)` + `Customer` |
| [x] | Đăng nhập | `POST /api/v1/auth/login` | Công khai | Account phải `ACTIVE`; kiểm tra `lockedUntil`; sai 5 lần khóa 15 phút; thành công reset counter + ghi `lastLoginAt`; lỗi chung chung |
| [x] | Làm mới token (Rotation) | `POST /api/v1/auth/refresh` | Công khai | Tìm SHA-256 hash, chưa revoke, chưa hết hạn; thu hồi token cũ, gán `replacedByTokenId`, cấp mới cùng `familyId`; dùng lại token đã revoke → revoke cả family |
| [x] | Đăng xuất | `POST /api/v1/auth/logout`, `/logout-all` | Đã đăng nhập | Revoke token hiện tại hoặc toàn bộ token của user (ghi `revokedReason`) |
| [x] | Quên / Đặt lại mật khẩu | `POST /api/v1/auth/forgot-password`, `/reset-password` | Công khai | Luôn trả 200; lưu `resetTokenHash`, `resetTokenExpiresAt`, `resetRequestedAt` trên `users` (hạn 15–30 phút, dùng xong xóa về `null`); đổi xong revoke hết refresh token; rate limit |
| [x] | Đổi mật khẩu | `POST /api/v1/auth/change-password` | Đã đăng nhập | Kiểm tra mật khẩu cũ, mật khẩu mới khác mật khẩu cũ và đạt chính sách; cập nhật `passwordChangedAt` |
| [x] | Xem / Sửa hồ sơ cá nhân | `GET/PUT /api/v1/profile` | Đã đăng nhập | Không cho sửa `email` và `role`; validate `phone` |
| [x] | Quản lý nhân viên | `POST/GET /api/v1/users`, `PATCH /api/v1/users/{id}/status` | `LOGISTICS_MANAGER` | Role hợp lệ (`Role` enum); không tự khóa mình, không khóa Manager cuối cùng; khi `INACTIVE` revoke refresh token; lọc role/status/keyword |

---

## P1 — Danh mục (Country, City, Vehicle, Regulation)
| Done | Chức năng | API | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | Danh sách nước theo loại đơn | `GET /api/v1/countries?scope=DOMESTIC\|INTERNATIONAL` | Mọi role | `DOMESTIC`: `homeCountry=true`; `INTERNATIONAL`: `partner=true` & không phải nước sở tại; chỉ `active=true` |
| [x] | Danh sách thành phố theo nước | `GET /api/v1/countries/{id}/cities` | Mọi role | Chỉ lấy `active=true` của đúng nước đó |
| [x] | CRUD Quốc gia / Thành phố | `/api/v1/admin/countries`, `/api/v1/admin/cities` | `LOGISTICS_MANAGER` | `isoCode` 2 chữ in hoa unique; tối đa 1 `homeCountry`; `timezone` hợp lệ (`ZoneId`); city không trùng tên trong 1 nước; soft delete `active=false` |
| [x] | CRUD Phương tiện | `/api/v1/vehicles` | `FLEET_COORDINATOR` | `codeOrPlate` unique; `capacityHorses ≥ 1`; không chuyển `MAINTENANCE` khi `IN_USE`; không xóa nếu đã có chuyến |
| [x] | CRUD Quy định kiểm dịch | `/api/v1/regulations` | `TRANSPORT_SPECIALIST` | Nước (và `city` nếu có) tồn tại; `requiredDocTypes` không rỗng; `quarantineDays ≥ 0`; `effectiveDate` hợp lệ; soft delete `active=false` |

---

## P2 — Customer & Horse (Flow 1 nền)
| Done | Chức năng | API | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | Hồ sơ khách hàng | `GET/PUT /api/v1/customers/profile`, `GET /api/v1/customers`, `GET /api/v1/customers/{id}` | `CUSTOMER`, `LOGISTICS_MANAGER` | `organizationName` bắt buộc; kiểm `taxCode` nếu có, `countryId` tồn tại; Manager xem danh sách có lọc & chi tiết |
| [x] | CRUD Ngựa đua | `/api/v1/horses` | `CUSTOMER` (của mình), `LOGISTICS_MANAGER` & `TRANSPORT_SPECIALIST` (xem) | `microchipNo` bắt buộc, unique, 15 chữ số; `birthDate` không ở tương lai & tuổi ≤ 40; `weightKg` 100–1000; chỉ sửa ngựa của mình; không xóa khi đang nằm trong đơn hoạt động |

---

## P3 — Notification (Nội bộ + API đọc)
| Done | Chức năng | API / Service | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | Service gửi thông báo nội bộ | `NotificationService.notify(...)` | Hệ thống | Gắn `orderId` / `tripId` khi có; dùng chung cho P4–P9 |
| [x] | Danh sách & đếm chưa đọc | `GET /api/v1/notifications`, `/unread-count` | Mọi role | Chỉ thấy của chính mình, phân trang, lọc `unreadOnly` |
| [x] | Đánh dấu đã đọc | `PATCH /api/v1/notifications/{id}/read`, `/read-all` | Mọi role | Kiểm tra quyền sở hữu thông báo, set `read=true`, `readAt` |

---

## P4 — Đơn vận chuyển & Phê duyệt (Flow 1 — Mốc Demo 1)
| Done | Chức năng | API | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | State Machine `OrderStatus` | `OrderStateMachine` | Hệ thống | Kiểm soát chuyển trạng thái tập trung, sai trả `409 Conflict` |
| [x] | Tạo đơn vận chuyển | `POST /api/v1/orders` | `CUSTOMER` | Tự gán `transportType`; check nước/city/không trùng điểm đi-đến; `requestedArrival > requestedDeparture`; đặt trước tối thiểu N ngày; `horseCount = horses.size() ≥ 1`; ngựa thuộc customer & không trùng lịch đơn khác; mỗi ngựa kèm `preTransportPhotoUrls` (URL Cloudinary, 1–5 ảnh/con) & `preTransportNote`; sinh `orderCode` |
| [x] | Xem danh sách & chi tiết đơn | `GET /api/v1/orders`, `GET /api/v1/orders/{id}` | `CUSTOMER` (của mình), Nhân viên | Dùng `@EntityGraph`/`JOIN FETCH`; lọc `status`, `transportType`, khoảng ngày, từ khóa |
| [x] | Sửa đơn | `PUT /api/v1/orders/{id}` | `CUSTOMER` | Chỉ sửa khi `PENDING`; áp lại toàn bộ validation lúc tạo |
| [x] | Hủy đơn | `POST /api/v1/orders/{id}/cancel` | `CUSTOMER`, `LOGISTICS_MANAGER` | Customer hủy khi `PENDING`/`APPROVED`/`DOC_PROCESSING`; từ `READY` chỉ Manager hủy; không hủy từ `IN_TRANSIT`; bắt buộc lý do |
| [x] | Duyệt đơn & Phân công phụ trách | `POST /api/v1/orders/{id}/approve`, `PATCH /api/v1/orders/{id}/assign` | `LOGISTICS_MANAGER` | Chỉ khi `PENDING` (duyệt); `quotedPrice > 0` & có `currency`; ghi `approvedBy`, `approvedAt`; tự sinh `LegalDocument` (`MISSING`) theo `Regulation` nước đến; gán/cập nhật `specialistId` (`TRANSPORT_SPECIALIST` `ACTIVE`) và `coordinatorId` (`FLEET_COORDINATOR` `ACTIVE`) + `assignedAt`; chuyển `DOC_PROCESSING` (hoặc `READY` nếu không yêu cầu giấy tờ); notify Customer, Specialist & Coordinator |
| [x] | Từ chối đơn | `POST /api/v1/orders/{id}/reject` | `LOGISTICS_MANAGER` | Chỉ khi `PENDING`; bắt buộc `rejectReason`; notify Customer |

---

## P5 — Hồ sơ Pháp lý & Kiểm dịch (Flow 2)
| Done | Chức năng | API | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | State Machine `ApprovalStatus` | `ApprovalStateMachine` | Hệ thống | `MISSING → SUBMITTED → UNDER_REVIEW → APPROVED/REJECTED`, sai trả `409` |
| [x] | Xem checklist giấy tờ của đơn | `GET /api/v1/orders/{id}/documents` | `CUSTOMER` (của mình), `TRANSPORT_SPECIALIST`, `LOGISTICS_MANAGER` | Nhóm theo ngựa, hiển thị `approvalStatus` & giấy tờ thiếu |
| [x] | Tải giấy tờ lên | `POST /api/v1/documents/{id}/upload` | `CUSTOMER`, `TRANSPORT_SPECIALIST` | PDF/JPG/PNG tối đa 10 MB; `docNumber` bắt buộc; `issueDate` không ở tương lai; `expiryDate > issueDate` & còn hạn tới ngày đến dự kiến; `OTHER` bắt buộc `docTypeOther`; chuyển `SUBMITTED`, set `uploadedBy`, `submittedAt` |
| [x] | Nộp cơ quan chức năng | `PATCH /api/v1/documents/{id}/submit` | `TRANSPORT_SPECIALIST` | Chuyển `SUBMITTED → UNDER_REVIEW`; `agency` và `agencyRefNo` bắt buộc |
| [x] | Cập nhật kết quả duyệt & tự đẩy `READY` | `PATCH /api/v1/documents/{id}/review` | `TRANSPORT_SPECIALIST` | `UNDER_REVIEW → APPROVED` hoặc `REJECTED` (bắt buộc `rejectReason`); ghi `verifiedBy`, `approvedAt`; từ chối thì notify Customer & đưa đơn về `DOC_PROCESSING`; đủ 100% `APPROVED` → đơn sang `READY` + notify `CLEARANCE_DONE` |
| [x] | Nhắc bổ sung giấy tờ | `POST /api/v1/orders/{id}/documents/remind` | `TRANSPORT_SPECIALIST` | Chỉ gửi khi còn `MISSING`/`REJECTED`; tối đa 1 lần/ngày/đơn; notify `DOC_REQUIRED` |

---

## P6 — Lập kế hoạch chuyến, Điểm dừng & Phân công (Flow 3)
| Done | Chức năng | API | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | Tạo / Sửa / Hủy chuyến | `POST /api/v1/orders/{orderId}/trips`, `PUT /api/v1/trips/{id}`, `POST /api/v1/trips/{id}/cancel` | `FLEET_COORDINATOR` | Đơn ở `APPROVED`/`DOC_PROCESSING`/`READY` và phải được gán cho chính Coordinator đó; xe `AVAILABLE`, đủ `capacityHorses`, không trùng lịch; `plannedEnd > plannedStart`, `plannedStart` không ở quá khứ; ghi `plannedBy = currentCoordinator`; sửa/hủy chỉ khi `PLANNED` |
| [x] | Quản lý điểm dừng | `POST/PUT/DELETE /api/v1/trips/{id}/stops`, `PATCH /api/v1/trips/{id}/stops/reorder` | `FLEET_COORDINATOR` | `sequenceNo` liên tục từ 1; đầu `ORIGIN`, cuối `DESTINATION`; `plannedArrival` tăng dần trong khoảng chuyến (`plannedDeparture` hợp lệ với lịch); `OTHER` bắt buộc `customTypeName`; tọa độ hợp lệ; chỉ sửa khi `PLANNED` (kiểm tra đủ `ORIGIN`/`DESTINATION` & `CUSTOMS` quốc tế khi `confirm`) |
| [x] | Phân công Tài xế / Escort | `POST /api/v1/trips/{id}/assignments`, `DELETE /api/v1/trips/{id}/assignments/{id}` | `FLEET_COORDINATOR` | User `ACTIVE`, role khớp `AssignmentRole` (`DRIVER` hoặc `ESCORT`); không trùng người/vai trên 1 chuyến; không trùng lịch chuyến khác; thay đổi làm mất `confirmed` (kiểm tra đủ đường bộ ≥ 1 `DRIVER`, mọi chuyến ≥ 1 `ESCORT` khi `confirm`) |
| [x] | Xác nhận kế hoạch chuyến | `POST /api/v1/trips/{id}/confirm` | `FLEET_COORDINATOR` | Đủ điểm dừng (`ORIGIN`, `DESTINATION`, quốc tế có `CUSTOMS`) + nhân sự tối thiểu (`ESCORT`, đường bộ có `DRIVER` trừ `AIR_STALL`) + người được phân công `ACTIVE` + xe `AVAILABLE`/đủ chỗ + giờ xuất phát chưa qua; set `confirmed=true`, `confirmedAt`; notify người được phân công |
| [x] | Xem chuyến được phân công | `GET /api/v1/my/trips`, `GET /api/v1/my/trips/{id}` | `DRIVER`, `ESCORT` | Chỉ xem chuyến được phân công (lọc `status`, sắp theo `plannedStart` giảm dần, phân trang); trả lịch trình, điểm dừng, ngựa kèm `stallNumber` & ghi chú, và đồng đội |

---

## P7 — Theo dõi Trạng thái, GPS & Nhật ký ngựa (Flow 4 — Mốc Demo 2)
| Done | Chức năng | API | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | State Machine `TripStatus` | `TripStateMachine` | Hệ thống | Kiểm soát luồng `PLANNED → DEPARTED → IN_TRANSIT → DELIVERED` và `PLANNED → CANCELLED` |
| [x] | Bắt đầu chuyến | `POST /api/v1/trips/{id}/start` | `DRIVER`, `ESCORT` | Chuyến `PLANNED` & `confirmed=true`; đơn phải `READY` (hoặc `IN_TRANSIT` nếu chặng sau cùng đơn); xe `AVAILABLE → IN_USE`; ghi `actualStart`, chuyến `DEPARTED`, đơn `IN_TRANSIT`, điểm `ORIGIN` sang `ARRIVED`, tạo log `DEPARTED` (`manual=false`), notify Coordinator & Customer |
| [x] | Báo cáo mốc lộ trình | `POST /api/v1/trips/{id}/status-logs` | `DRIVER`, `ESCORT`, `FLEET_COORDINATOR` | Người báo phải được phân công (hoặc Coordinator nhập thay `manual=true`); chỉ nhận `ARRIVED_STOP`/`CUSTOMS_CLEARED`; check thứ tự `stopId`, `CUSTOMS_CLEARED` chỉ tại `CUSTOMS` đã `ARRIVED`; không trùng trạng thái; `reportedAt` không tương lai (> 5p), không quá 24h, không trước `actualStart`/điểm trước; tọa độ đủ cặp & `photoUrl` hợp lệ; cập nhật stop + chuyến `DEPARTED → IN_TRANSIT` |
| [x] | Cập nhật tọa độ GPS & lưu lịch sử di chuyển | `POST /api/v1/trips/{id}/location` | `DRIVER`, `ESCORT` | Chuyến `DEPARTED`/`IN_TRANSIT` & người gửi được phân công; `latitude` `[-90, 90]`, `longitude` `[-180, 180]`, `speedKmh ≥ 0` (optional), `heading` `0–360` (optional); throttle tối thiểu 10 giây/lần (`429`); cập nhật `currentLat`, `currentLng`, `lastLocationAt` trên `Trip`; lưu `TripLocationLog` khi dịch chuyển `≥ 100m` hoặc cách điểm trước `≥ 60 giây`; tự kiểm tra **lệch tuyến (`ROUTE_DEVIATION`)** & **dừng bất thường ngoài điểm dừng (`UNEXPECTED_STOP`)** (bỏ qua `AIR_STALL`) → tạo `Incident(OPEN)` & notify Coordinator/Manager kèm cooldown chống spam (`TrackingProperties` / `.env`) |
| [x] | Điều chỉnh trạng thái điểm dừng thủ công | `PATCH /api/v1/trips/{id}/stops/{stopId}/status` | `FLEET_COORDINATOR` | Coordinator phụ trách đơn; chuyến `DEPARTED`/`IN_TRANSIT`; không sửa `ORIGIN`; bắt buộc `reason`; chuyển hợp lệ `PENDING→ARRIVED/SKIPPED`, `ARRIVED→CLEARED/PENDING`, `CLEARED→ARRIVED`, `SKIPPED→PENDING/ARRIVED` (`CLEARED` chỉ `CUSTOMS`); giữ thứ tự lộ trình & thời gian; ghi `TripStatusLog(manual=true)` (`ARRIVED_STOP`/`CUSTOMS_CLEARED`/`STOP_SKIPPED`/`STOP_REVERTED`) |
| [x] | Ghi nhận & xem nhật ký sức khỏe ngựa | `POST/GET /api/v1/trips/{id}/horse-conditions` | `DRIVER`, `ESCORT` (ghi); `CUSTOMER` (đơn mình), Staff (xem) | Ngựa thuộc đơn của chuyến; chọn `stage` (`PRE_DEPARTURE`, `IN_TRANSIT`, `ON_ARRIVAL`); `NOT_EATING`/`STRESSED`/`CLIMATE_CHANGE` bắt buộc `note`; tối đa 5 ảnh JPG/PNG ≤ 5 MB (`photoUrls`); bất thường → notify Coordinator & Manager |
| [x] | Theo dõi lộ trình & bản đồ GPS | `GET /api/v1/orders/{id}/tracking`, `GET /api/v1/trips/{id}/tracking` | `CUSTOMER` (đơn mình), `LOGISTICS_MANAGER`, `FLEET_COORDINATOR`, `TRANSPORT_SPECIALIST`, `DRIVER`/`ESCORT` (chuyến được giao) | Trả điểm dừng, log mốc trạng thái, GPS cuối + `lastLocationAt`, chuỗi tọa độ di chuyển (`TripLocationLog`) để vẽ bản đồ, cảnh báo/sự cố đang mở (`OPEN`/`HANDLING`), và tóm tắt sức khỏe ngựa |

---

## P8 — Sự cố & Đổi lộ trình khẩn cấp (Flow 5)
| Done | Chức năng | API | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | Báo cáo sự cố | `POST /api/v1/trips/{id}/incidents` | `DRIVER`, `ESCORT`, `FLEET_COORDINATOR` | Chuyến `DEPARTED`/`IN_TRANSIT`; `description` 10–2000 ký tự; `latitude`/`longitude` (tùy chọn, fallback từ GPS cuối của chuyến nếu có); `HORSE_MEDICAL` bắt buộc `horseId` thuộc chuyến; notify Coordinator & Manager (`HIGH`/`CRITICAL` báo cả Customer) |
| [x] | Danh sách & xử lý sự cố | `GET /api/v1/incidents`, `GET /api/v1/incidents/{id}`, `PATCH /api/v1/incidents/{id}/status` | `FLEET_COORDINATOR`, `LOGISTICS_MANAGER`, `DRIVER`/`ESCORT` | State Machine `OPEN → HANDLING → RESOLVED`; `RESOLVED` bắt buộc `resolutionNote`, ghi `resolvedBy`, `resolvedAt` |
| [x] | Đề xuất đổi lộ trình | `POST /api/v1/incidents/{id}/route-change` | `FLEET_COORDINATOR` | `reason`, `newRouteSummary` bắt buộc; `extraCost ≥ 0`; `newEta > now`; tối đa 1 yêu cầu `PENDING` mỗi chuyến |
| [x] | Duyệt / Từ chối đổi lộ trình | `POST /api/v1/route-changes/{id}/approve`, `/reject` | `LOGISTICS_MANAGER` | Phải `PENDING`; từ chối bắt buộc `decisionNote`; duyệt cập nhật `TripStop` + `plannedEnd = newEta` trong 1 transaction, ghi nhận `extraCost`, notify các bên |

---

## P9 — Bàn giao & Nghiệm thu (Flow 6)
| Done | Chức năng | API | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | Tạo biên bản bàn giao | `POST /api/v1/trips/{id}/handover` | `DRIVER`, `ESCORT` | Chuyến đã `ARRIVED` tại `DESTINATION`; mỗi chuyến 1 handover; bắt buộc `receiverName`, `receiverPhone`, `horseConditionOnArrival`, `signatureUrl`, `photoUrl`; chuyển chuyến `DELIVERED`, ghi `actualEnd`, trả xe `AVAILABLE`; đủ mọi chuyến `DELIVERED` → đơn `DELIVERED` + notify Customer |
| [x] | Khách xác nhận & đánh giá | `POST /api/v1/handovers/{id}/confirm` | `CUSTOMER` (đơn mình) | Chưa xác nhận; `rating` 1–5 (nếu có), `feedback` ≤ 2000 ký tự; ghi `confirmedAt`, đơn thành `COMPLETED` |
| [x] | Chốt chi phí thực tế | `PATCH /api/v1/orders/{id}/final-cost` | `LOGISTICS_MANAGER` | Đơn `DELIVERED` hoặc `COMPLETED`; `actualCost ≥ 0` |

---

## P10 — Báo cáo Manager & Tác vụ chạy nền
| Done | Chức năng | API / Job | Ai dùng | Validation & Quy tắc chính |
|---|---|---|---|---|
| [x] | Báo cáo doanh thu | `GET /api/v1/reports/revenue?from&to&groupBy` | `LOGISTICS_MANAGER` | `from ≤ to`, tối đa 366 ngày; `groupBy ∈ {month, customer, transportType}`; tổng `quotedPrice` đơn `COMPLETED`, gom theo `currency` |
| [x] | Báo cáo chi phí & On-time delivery & Tổng quan | `GET /api/v1/reports/costs`, `/on-time-delivery`, `/summary` | `LOGISTICS_MANAGER` | `actualCost` vs `extraCost`; tỷ lệ `actualEnd ≤ plannedEnd + tolerance`; dashboard tổng quan |
| [x] | Xuất file báo cáo (tùy chọn) | `GET /api/v1/reports/*/export` | `LOGISTICS_MANAGER` | CSV / Excel |
| [x] | Job nền tự động | `@Scheduled` (`ScheduledJobs`) | Hệ thống | Dọn `refresh_tokens` hết hạn/revoked & `resetToken*` quá hạn (ngày); nhắc giấy tờ sắp hết hạn/còn thiếu trước 7 & 3 ngày (ngày); giám sát chuyến đang `DEPARTED`/`IN_TRANSIT` (mỗi 5–15 phút): cảnh báo **mất tín hiệu GPS (`GPS_SIGNAL_LOST`)** khi `lastLocationAt` cũ hơn ngưỡng (trừ `AIR_STALL`) & cảnh báo **trễ mốc/trễ giờ đến (`DELAY_WARNING`)** tới Coordinator, Manager (và Customer nếu ảnh hưởng giờ giao), chống spam bằng cooldown (`NotificationService.existsSince`); tự xác nhận bàn giao sau N ngày; nhắc đơn `PENDING` quá N ngày |

---

## Tiến độ tự động phát hiện từ Code (Auto-generated)

<!-- AUTO-GENERATED-PROGRESS:START -->
> Tự động cập nhật bởi `java scripts/SyncDocs.java`.

- **Tiến độ checklist:** `63/63` hạng mục (100%)
- **Thành phần đã có trong code:** `24` Controllers (`104` endpoints), `37` Services, `27` Repositories

### Endpoints đã triển khai

| Controller | Method | Path | Handler |
|---|---|---|---|
| `AdminCityController` | `GET` | `/api/v1/admin/cities` | `searchCities()` |
| `AdminCityController` | `GET` | `/api/v1/admin/cities/{id}` | `getCity()` |
| `AdminCityController` | `POST` | `/api/v1/admin/cities` | `createCity()` |
| `AdminCityController` | `PUT` | `/api/v1/admin/cities/{id}` | `updateCity()` |
| `AdminCityController` | `DELETE` | `/api/v1/admin/cities/{id}` | `deactivateCity()` |
| `AdminCountryController` | `GET` | `/api/v1/admin/countries` | `searchCountries()` |
| `AdminCountryController` | `GET` | `/api/v1/admin/countries/{id}` | `getCountry()` |
| `AdminCountryController` | `POST` | `/api/v1/admin/countries` | `createCountry()` |
| `AdminCountryController` | `PUT` | `/api/v1/admin/countries/{id}` | `updateCountry()` |
| `AdminCountryController` | `DELETE` | `/api/v1/admin/countries/{id}` | `deactivateCountry()` |
| `AuthController` | `POST` | `/api/v1/auth/register` | `register()` |
| `AuthController` | `POST` | `/api/v1/auth/login` | `login()` |
| `AuthController` | `POST` | `/api/v1/auth/refresh` | `refresh()` |
| `AuthController` | `POST` | `/api/v1/auth/logout` | `logout()` |
| `AuthController` | `POST` | `/api/v1/auth/logout-all` | `logoutAll()` |
| `AuthController` | `POST` | `/api/v1/auth/change-password` | `changePassword()` |
| `AuthController` | `POST` | `/api/v1/auth/forgot-password` | `forgotPassword()` |
| `AuthController` | `POST` | `/api/v1/auth/reset-password` | `resetPassword()` |
| `CountryController` | `GET` | `/api/v1/countries` | `listCountries()` |
| `CountryController` | `GET` | `/api/v1/countries/{id}/cities` | `listCities()` |
| `CustomerController` | `GET` | `/api/v1/customers/profile` | `getMyProfile()` |
| `CustomerController` | `PUT` | `/api/v1/customers/profile` | `updateMyProfile()` |
| `CustomerController` | `GET` | `/api/v1/customers` | `searchCustomers()` |
| `CustomerController` | `GET` | `/api/v1/customers/{id}` | `getCustomer()` |
| `FileController` | `POST` | `/api/v1/files/upload` | `uploadFile()` |
| `FileController` | `GET` | `/api/v1/files/{directory}/{year}/{month}/{filename}` | `loadLocalFile()` |
| `HandoverController` | `POST` | `/api/v1/trips/{id}/handover` | `createHandover()` |
| `HandoverController` | `GET` | `/api/v1/trips/{id}/handover` | `getHandoverByTrip()` |
| `HandoverController` | `POST` | `/api/v1/handovers/{id}/confirm` | `confirmHandover()` |
| `HorseConditionController` | `POST` | `/api/v1/trips/{id}/horse-conditions` | `recordCondition()` |
| `HorseConditionController` | `GET` | `/api/v1/trips/{id}/horse-conditions` | `listConditions()` |
| `HorseController` | `GET` | `/api/v1/horses` | `searchHorses()` |
| `HorseController` | `GET` | `/api/v1/horses/{id}` | `getHorse()` |
| `HorseController` | `POST` | `/api/v1/horses` | `createHorse()` |
| `HorseController` | `PUT` | `/api/v1/horses/{id}` | `updateHorse()` |
| `HorseController` | `DELETE` | `/api/v1/horses/{id}` | `deleteHorse()` |
| `IncidentController` | `POST` | `/api/v1/trips/{id}/incidents` | `reportIncident()` |
| `IncidentController` | `GET` | `/api/v1/incidents` | `listIncidents()` |
| `IncidentController` | `GET` | `/api/v1/incidents/{id}` | `getIncident()` |
| `IncidentController` | `PATCH` | `/api/v1/incidents/{id}/status` | `updateStatus()` |
| `LegalDocumentController` | `GET` | `/api/v1/orders/{id}/documents` | `getOrderDocuments()` |
| `LegalDocumentController` | `POST` | `/api/v1/documents/{id}/upload` | `uploadDocument()` |
| `LegalDocumentController` | `PATCH` | `/api/v1/documents/{id}/submit` | `submitToAgency()` |
| `LegalDocumentController` | `PATCH` | `/api/v1/documents/{id}/review` | `reviewDocument()` |
| `LegalDocumentController` | `POST` | `/api/v1/orders/{id}/documents/remind` | `remindMissingDocuments()` |
| `MyTripController` | `GET` | `/api/v1/my/trips` | `getMyTrips()` |
| `MyTripController` | `GET` | `/api/v1/my/trips/{id}` | `getMyTrip()` |
| `NotificationController` | `GET` | `/api/v1/notifications` | `getMyNotifications()` |
| `NotificationController` | `GET` | `/api/v1/notifications/unread-count` | `getUnreadCount()` |
| `NotificationController` | `PATCH` | `/api/v1/notifications/{id}/read` | `markAsRead()` |
| `NotificationController` | `PATCH` | `/api/v1/notifications/read-all` | `markAllAsRead()` |
| `OrderController` | `POST` | `/api/v1/orders` | `createOrder()` |
| `OrderController` | `GET` | `/api/v1/orders` | `searchOrders()` |
| `OrderController` | `GET` | `/api/v1/orders/{id}` | `getOrder()` |
| `OrderController` | `PUT` | `/api/v1/orders/{id}` | `updateOrder()` |
| `OrderController` | `POST` | `/api/v1/orders/{id}/cancel` | `cancelOrder()` |
| `OrderController` | `POST` | `/api/v1/orders/{id}/approve` | `approveOrder()` |
| `OrderController` | `POST` | `/api/v1/orders/{id}/reject` | `rejectOrder()` |
| `OrderController` | `PATCH` | `/api/v1/orders/{id}/assign` | `assignOrder()` |
| `OrderFinalCostController` | `PATCH` | `/api/v1/orders/{id}/final-cost` | `updateFinalCost()` |
| `ProfileController` | `GET` | `/api/v1/profile` | `getProfile()` |
| `ProfileController` | `PUT` | `/api/v1/profile` | `updateProfile()` |
| `RegulationController` | `GET` | `/api/v1/regulations` | `searchRegulations()` |
| `RegulationController` | `GET` | `/api/v1/regulations/{id}` | `getRegulation()` |
| `RegulationController` | `POST` | `/api/v1/regulations` | `createRegulation()` |
| `RegulationController` | `PUT` | `/api/v1/regulations/{id}` | `updateRegulation()` |
| `RegulationController` | `DELETE` | `/api/v1/regulations/{id}` | `deactivateRegulation()` |
| `ReportController` | `GET` | `/api/v1/reports/revenue` | `getRevenue()` |
| `ReportController` | `GET` | `/api/v1/reports/costs` | `getCosts()` |
| `ReportController` | `GET` | `/api/v1/reports/on-time-delivery` | `getOnTimeDelivery()` |
| `ReportController` | `GET` | `/api/v1/reports/summary` | `getSummary()` |
| `ReportController` | `GET` | `/api/v1/reports/revenue/export` | `exportRevenue()` |
| `ReportController` | `GET` | `/api/v1/reports/costs/export` | `exportCosts()` |
| `ReportController` | `GET` | `/api/v1/reports/on-time-delivery/export` | `exportOnTimeDelivery()` |
| `ReportController` | `GET` | `/api/v1/reports/summary/export` | `exportSummary()` |
| `RouteChangeController` | `POST` | `/api/v1/incidents/{id}/route-change` | `proposeRouteChange()` |
| `RouteChangeController` | `POST` | `/api/v1/route-changes/{id}/approve` | `approve()` |
| `RouteChangeController` | `POST` | `/api/v1/route-changes/{id}/reject` | `reject()` |
| `RouteChangeController` | `GET` | `/api/v1/route-changes` | `listRouteChanges()` |
| `TrackingController` | `GET` | `/api/v1/orders/{id}/tracking` | `getOrderTracking()` |
| `TrackingController` | `GET` | `/api/v1/trips/{id}/tracking` | `getTripTracking()` |
| `TripController` | `POST` | `/api/v1/orders/{orderId}/trips` | `createTrip()` |
| `TripController` | `PUT` | `/api/v1/trips/{id}` | `updateTrip()` |
| `TripController` | `POST` | `/api/v1/trips/{id}/confirm` | `confirmTrip()` |
| `TripController` | `POST` | `/api/v1/trips/{id}/cancel` | `cancelTrip()` |
| `TripController` | `POST` | `/api/v1/trips/{id}/stops` | `addStop()` |
| `TripController` | `PUT` | `/api/v1/trips/{id}/stops/{stopId}` | `updateStop()` |
| `TripController` | `DELETE` | `/api/v1/trips/{id}/stops/{stopId}` | `deleteStop()` |
| `TripController` | `PATCH` | `/api/v1/trips/{id}/stops/reorder` | `reorderStops()` |
| `TripController` | `POST` | `/api/v1/trips/{id}/assignments` | `addAssignment()` |
| `TripController` | `DELETE` | `/api/v1/trips/{id}/assignments/{assignmentId}` | `deleteAssignment()` |
| `TripExecutionController` | `POST` | `/api/v1/trips/{id}/start` | `startTrip()` |
| `TripExecutionController` | `POST` | `/api/v1/trips/{id}/status-logs` | `reportStatusLog()` |
| `TripExecutionController` | `POST` | `/api/v1/trips/{id}/location` | `updateLocation()` |
| `TripExecutionController` | `PATCH` | `/api/v1/trips/{id}/stops/{stopId}/status` | `adjustStopStatus()` |
| `UserController` | `POST` | `/api/v1/users` | `createUser()` |
| `UserController` | `GET` | `/api/v1/users` | `listUsers()` |
| `UserController` | `GET` | `/api/v1/users/{id}` | `getUser()` |
| `UserController` | `PATCH` | `/api/v1/users/{id}/status` | `updateUserStatus()` |
| `VehicleController` | `GET` | `/api/v1/vehicles` | `searchVehicles()` |
| `VehicleController` | `GET` | `/api/v1/vehicles/{id}` | `getVehicle()` |
| `VehicleController` | `POST` | `/api/v1/vehicles` | `createVehicle()` |
| `VehicleController` | `PUT` | `/api/v1/vehicles/{id}` | `updateVehicle()` |
| `VehicleController` | `DELETE` | `/api/v1/vehicles/{id}` | `deleteVehicle()` |
<!-- AUTO-GENERATED-PROGRESS:END -->
