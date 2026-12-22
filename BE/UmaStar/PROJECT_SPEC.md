# Hệ thống Quản lý Vận chuyển Ngựa đua Xuyên Quốc gia
**Cross-Border Racehorse Transport System (UmaStar)**

---

## Actors
1. **Logistics Manager** (Quản lý Điều hành Logistics)
2. **Transport Specialist** (Chuyên viên Thủ tục & Kiểm dịch)
3. **Fleet & Route Coordinator** (Điều phối viên Đội xe & Lộ trình)
4. **Vehicle Driver / Escort** — tách thành 2 role trong hệ thống: **Driver** (Tài xế) và **Escort** (Nhân viên đi kèm)
5. **Customer** (Khách hàng - CLB / Chủ ngựa)

---

## Main Features

### 1. Logistics Manager (Quản lý Điều hành Logistics)
- Tiếp nhận, báo giá và phê duyệt các đơn hàng vận chuyển ngựa đua trong nước và quốc tế.
- Phân công Chuyên viên thủ tục (`Transport Specialist`) và Điều phối viên (`Fleet Coordinator`) phụ trách từng đơn hàng.
- Xử lý và phê duyệt các phương án thay đổi lộ trình hoặc chi phí phát sinh trong trường hợp khẩn cấp; chốt chi phí thực tế sau khi giao hàng.
- Xem báo cáo doanh thu, chi phí vận hành và chỉ số hiệu suất hoàn thành chuyến đi (On-time delivery).

### 2. Transport Specialist (Chuyên viên Thủ tục & Kiểm dịch)
- Quản lý danh mục quy định y tế, kiểm dịch và hải quan của từng quốc gia/cửa khẩu.
- Tiếp nhận đơn được Manager giao, theo dõi và thẩm định bộ hồ sơ vận chuyển số hóa cho từng con ngựa (Giấy chứng nhận tiêm phòng, Hộ chiếu ngựa, Giấy phép xuất nhập cảnh).
- Theo dõi tiến độ phê duyệt hồ sơ từ các cơ quan chức năng (Bộ Nông nghiệp, Hải quan, Đơn vị kiểm dịch).
- Gửi thông báo và hướng dẫn khách hàng bổ sung các giấy tờ pháp lý còn thiếu trước ngày khởi hành.

### 3. Fleet & Route Coordinator (Điều phối viên Đội xe & Lộ trình)
- Quản lý danh sách phương tiện chuyên dụng (xe tải chở ngựa, khoang máy bay, thùng vận chuyển - Stalls).
- Tiếp nhận đơn được Manager giao, tạo chuyến vận chuyển (`Trip`), chọn phương tiện và xây dựng lộ trình gồm các điểm dừng nghỉ, trạm kiểm dịch và trạm tiếp nhiên liệu (`TripStop`).
- Phân công Tài xế (`DRIVER`) và Nhân viên đi kèm (`ESCORT`) thực hiện từng chuyến đi (`TripAssignment`) và xác nhận kế hoạch chuyến.
- Cập nhật thủ công hoặc theo dõi trạng thái tiến độ và vị trí GPS của chuyến đi theo từng chặng (Khởi hành, Đến điểm dừng, Đã thông quan, Đã giao); tiếp nhận cảnh báo tự động khi lệch tuyến, dừng bất thường, mất tín hiệu GPS hoặc trễ lịch.
- Điều chỉnh lịch trình, xử lý sự cố và gửi đề xuất đổi lộ trình/chi phí phát sinh lên Manager duyệt khi có tình huống khẩn cấp.

### 4. Vehicle Driver / Escort (Tài xế / Nhân viên đi kèm)
- Xem lịch trình chuyến đi, danh sách ngựa phụ trách và danh sách điểm dừng nghỉ được phân công.
- Báo cáo trạng thái chuyến đi thủ công tại mỗi điểm mốc (Đã xuất phát, Đã tới điểm dừng, Đã hoàn thành thông quan).
- Ghi nhận nhật ký trạng thái của ngựa trong suốt chuyến đi (Sức khỏe ổn định, Bỏ ăn, Căng thẳng, Khí hậu thay đổi) bằng văn bản và hình ảnh.
- Gửi báo cáo sự cố khẩn cấp (Hỏng xe, Kẹt xe kéo dài, Sự cố y tế của ngựa) về trung tâm điều hành và phát tọa độ GPS định kỳ trong quá trình di chuyển.

### 5. Customer (Khách hàng - CLB / Chủ ngựa)
- Tạo yêu cầu đặt dịch vụ vận chuyển ngựa đua (Địa điểm đi/đến, Thời gian, Số lượng ngựa, Yêu cầu đặc biệt) kèm ảnh minh chứng tình trạng khỏe mạnh của **từng con ngựa** trước khi vận chuyển (lưu qua Cloudinary).
- Tải lên các giấy tờ lý lịch và hồ sơ y tế của ngựa theo yêu cầu của đơn vị vận chuyển.
- Theo dõi tiến độ vị trí GPS (lịch sử di chuyển trên bản đồ) và trạng thái cập nhật theo từng chặng thời gian thực; nhận cảnh báo khi có sự cố nghiêm trọng hoặc trễ giờ bàn giao.
- Nhận thông báo khi ngựa hoàn tất thông quan hoặc đã tới địa điểm bàn giao an toàn.

---

## Core Business Flows
- **Flow 1:** Luồng Tạo & Phê duyệt Yêu cầu Vận chuyển
- **Flow 2:** Luồng Quản lý Hồ sơ Pháp lý & Kiểm dịch Thông quan
- **Flow 3:** Luồng Lập Kế hoạch Lộ trình & Điều phối Phương tiện
- **Flow 4:** Luồng Cập nhật Trạng thái & Nhật ký Lộ trình
- **Flow 5:** Luồng Xử lý Sự cố & Điều chỉnh Lộ trình Khẩn cấp
- **Flow 6:** Luồng Bàn giao & Nghiệm thu Chuyến đi

---

## Toàn cảnh Backend hiện tại (Auto-generated)

<!-- AUTO-GENERATED-BACKEND:START -->
> Phần này được tự động sinh từ toàn bộ mã nguồn trong `src/main/java/umastar/**` và `src/main/resources/**` bằng `java scripts/SyncDocs.java`.

### Kiến trúc Package & File hiện có

| Package | Loại | Tên | Mô tả |
|---|---|---|---|
| `umastar` | `class` | [`UmaStarApplication`](src/main/java/umastar/UmaStarApplication.java) | `@SpringBootApplication` |
| `umastar.config` | `class` | [`CloudinaryProperties`](src/main/java/umastar/config/CloudinaryProperties.java) | Cấu hình Cloudinary đọc từ {@code application.properties} / {@code .env} ({@code CLOUDINARY_ }). |
| `umastar.config` | `class` | [`CorsConfig`](src/main/java/umastar/config/CorsConfig.java) | CORS cho phep frontend (trinh duyet) goi API. Chi cac origin liet ke trong CORS_ALLOWED_ORIGINS (cach nhau bang dau phay) moi duoc phep; de trong nghia la tu choi moi origin. Khong cho dung " " va khong bat allowCredentials: xac thuc bang header Authorization (Bearer), khong phu thuoc cookie nen khong can. |
| `umastar.config` | `class` | [`DataSeeder`](src/main/java/umastar/config/DataSeeder.java) | Tao tai khoan mac dinh cho tung Role tu .env khi he thong chua co user nao thuoc role do. - Moi role chi seed neu duoc cau hinh du email & password trong .env (de trong se tu bo qua). - Rieng role CUSTOMER se tao kem ho so Customer (1-1) de dat don/them ngua duoc ngay. - An toan khi khoi dong lai: da co user cua role do thi bo qua. Khong ghi mat khau ra log. - User va ho so Customer duoc luu trong CUNG MOT transaction: loi giua chung thi khong de lai user mo coi (neu khong, lan khoi dong sau thay da co role CUSTOMER se bo qua va khong bao gio tao lai ho so). |
| `umastar.config` | `class` | [`EnumCheckConstraintSync`](src/main/java/umastar/config/EnumCheckConstraintSync.java) | Hibernate {@code ddl-auto=update} chỉ tạo CHECK constraint cho cột {@code @Enumerated(EnumType.STRING)} lúc tạo bảng lần đầu, không tự cập nhật khi bổ sung hằng số enum mới (ví dụ thêm {@code ROUTE_DEVIATION}, {@code UNEXPECTED_STOP} vào {@link IncidentType}). Thành phần này đồng bộ lại CHECK constraint trên PostgreSQL lúc khởi động để DB cũ không lỗi khi ghi giá trị enum mới. |
| `umastar.config` | `class` | [`JobProperties`](src/main/java/umastar/config/JobProperties.java) | Ngưỡng và cấu hình của các tác vụ chạy nền ({@code ScheduledJobs}) đọc từ {@code application.properties} / {@code .env}. Lịch chạy (cron) tính theo múi giờ {@link #zone}; ngưỡng cảnh báo GPS dùng chung {@code app.tracking.alert-cooldown-minutes} cho thời gian chờ giữa hai cảnh báo. |
| `umastar.config` | `class` | [`OpenApiConfig`](src/main/java/umastar/config/OpenApiConfig.java) | `@Configuration` |
| `umastar.config` | `class` | [`OrderProperties`](src/main/java/umastar/config/OrderProperties.java) | Cấu hình nghiệp vụ đơn vận chuyển đọc từ {@code application.properties} / {@code .env}. |
| `umastar.config` | `class` | [`ReportProperties`](src/main/java/umastar/config/ReportProperties.java) | Cấu hình báo cáo quản lý đọc từ {@code application.properties} / {@code .env}. |
| `umastar.config` | `class` | [`SchedulingConfig`](src/main/java/umastar/config/SchedulingConfig.java) | Bật cơ chế {@code @Scheduled}; đặt {@code JOBS_ENABLED=false} để tắt toàn bộ tác vụ chạy nền (để trống hoặc không khai báo là bật). |
| `umastar.config` | `class` | [`SecurityConfig`](src/main/java/umastar/config/SecurityConfig.java) | Cau hinh Spring Security (stateless JWT, mo Swagger/Auth, tra JSON cho 401/403). |
| `umastar.config` | `class` | [`SeedProperties`](src/main/java/umastar/config/SeedProperties.java) | Cau hinh danh sach tai khoan seed theo tung Role tu application.properties / .env. |
| `umastar.config` | `class` | [`TrackingProperties`](src/main/java/umastar/config/TrackingProperties.java) | Ngưỡng theo dõi GPS và cảnh báo chuyến đang chạy, đọc từ {@code application.properties} / {@code .env}. |
| `umastar.controller` | `class` | [`AdminCityController`](src/main/java/umastar/controller/AdminCityController.java) | API quản trị danh mục thành phố (chỉ dành cho Logistics Manager). |
| `umastar.controller` | `class` | [`AdminCountryController`](src/main/java/umastar/controller/AdminCountryController.java) | API quản trị danh mục quốc gia (chỉ dành cho Logistics Manager). |
| `umastar.controller` | `class` | [`AuthController`](src/main/java/umastar/controller/AuthController.java) | API xác thực & tài khoản. Chỉ nhận/trả DTO, mọi nghiệp vụ nằm ở {@link AuthService}. |
| `umastar.controller` | `class` | [`CountryController`](src/main/java/umastar/controller/CountryController.java) | API danh mục quốc gia và thành phố (mọi người dùng đã đăng nhập đều xem được). |
| `umastar.controller` | `class` | [`CustomerController`](src/main/java/umastar/controller/CustomerController.java) | API hồ sơ khách hàng: khách tự xem/sửa hồ sơ của mình, Logistics Manager xem danh sách khách hàng. |
| `umastar.controller` | `class` | [`FileController`](src/main/java/umastar/controller/FileController.java) | API tải ảnh và tài liệu lên hệ thống lưu trữ (Cloudinary hoặc Local). Mọi người dùng đã đăng nhập đều dùng được. |
| `umastar.controller` | `class` | [`HandoverController`](src/main/java/umastar/controller/HandoverController.java) | Bàn giao & nghiệm thu (Flow 6). Gốc {@code /api/v1} vì có API theo chuyến và API theo biên bản. |
| `umastar.controller` | `class` | [`HorseConditionController`](src/main/java/umastar/controller/HorseConditionController.java) | Nhật ký sức khỏe ngựa trên chuyến (Flow 4). Gốc {@code /api/v1} vì các API đều theo chuyến. |
| `umastar.controller` | `class` | [`HorseController`](src/main/java/umastar/controller/HorseController.java) | API quản lý ngựa đua: khách hàng CRUD ngựa của mình; Logistics Manager và Transport Specialist chỉ xem. |
| `umastar.controller` | `class` | [`IncidentController`](src/main/java/umastar/controller/IncidentController.java) | Sự cố trên chuyến và xử lý khẩn cấp (Flow 5). Gốc {@code /api/v1} vì có API theo chuyến và API theo sự cố. |
| `umastar.controller` | `class` | [`LegalDocumentController`](src/main/java/umastar/controller/LegalDocumentController.java) | API giấy tờ pháp lý & kiểm dịch (Flow 2). Gốc {@code /api/v1} vì có cả API theo đơn ({@code /orders/{id}/documents}) lẫn theo giấy tờ ({@code /documents/{id}/...}). |
| `umastar.controller` | `class` | [`MyTripController`](src/main/java/umastar/controller/MyTripController.java) | Chuyến được phân công cho Tài xế / Escort (Flow 3 — phía thực hiện). Chỉ thấy chuyến của chính mình. |
| `umastar.controller` | `class` | [`NotificationController`](src/main/java/umastar/controller/NotificationController.java) | API thông báo của chính người dùng đang đăng nhập (mọi role); không có API tạo thông báo vì chỉ hệ thống gửi. |
| `umastar.controller` | `class` | [`OrderController`](src/main/java/umastar/controller/OrderController.java) | API đơn vận chuyển (Flow 1). |
| `umastar.controller` | `class` | [`OrderFinalCostController`](src/main/java/umastar/controller/OrderFinalCostController.java) | Chốt chi phí thực tế của đơn (Flow 6). |
| `umastar.controller` | `class` | [`ProfileController`](src/main/java/umastar/controller/ProfileController.java) | API xem và cập nhật hồ sơ cá nhân của người dùng đang đăng nhập. |
| `umastar.controller` | `class` | [`RegulationController`](src/main/java/umastar/controller/RegulationController.java) | API quản lý quy định kiểm dịch (Transport Specialist CRUD; Logistics Manager xem tất cả; Customer chỉ xem quy định còn hiệu lực). |
| `umastar.controller` | `class` | [`ReportController`](src/main/java/umastar/controller/ReportController.java) | Báo cáo quản lý (Flow 7): chỉ Logistics Manager xem. |
| `umastar.controller` | `class` | [`RouteChangeController`](src/main/java/umastar/controller/RouteChangeController.java) | Đổi lộ trình khẩn cấp (Flow 5). Gốc {@code /api/v1} vì có API theo sự cố và API theo yêu cầu đổi lộ trình. |
| `umastar.controller` | `class` | [`TrackingController`](src/main/java/umastar/controller/TrackingController.java) | Theo dõi lộ trình và bản đồ GPS (Flow 4). Gốc {@code /api/v1} vì các API theo đơn và theo chuyến. |
| `umastar.controller` | `class` | [`TripController`](src/main/java/umastar/controller/TripController.java) | API lập kế hoạch chuyến vận chuyển (Flow 3). Gốc {@code /api/v1} vì có cả API theo đơn ({@code /orders/{orderId}/trips}) lẫn theo chuyến ({@code /trips/{id}}). |
| `umastar.controller` | `class` | [`TripExecutionController`](src/main/java/umastar/controller/TripExecutionController.java) | Thực hiện chuyến trên đường (Flow 4): thao tác của Tài xế / Escort được phân công. Gốc {@code /api/v1} vì các API đều theo chuyến. |
| `umastar.controller` | `class` | [`UserController`](src/main/java/umastar/controller/UserController.java) | API quản lý tài khoản nhân viên & người dùng (chỉ dành cho Logistics Manager). |
| `umastar.controller` | `class` | [`VehicleController`](src/main/java/umastar/controller/VehicleController.java) | API quản lý phương tiện vận chuyển (Fleet Coordinator quản lý toàn bộ; Logistics Manager chỉ xem). |
| `umastar.dto.request` | `record` | [`AdjustStopStatusRequest`](src/main/java/umastar/dto/request/AdjustStopStatusRequest.java) | Coordinator điều chỉnh trạng thái một điểm dừng ({@code PATCH /api/v1/trips/{id}/stops/{stopId}/status}). Bắt buộc có lý do để truy vết. {@code occurredAt} là giờ sự việc thực sự xảy ra (bỏ trống nghĩa là bây giờ); chỉ dùng làm giờ đến khi chuyển sang ARRIVED. |
| `umastar.dto.request` | `record` | [`ApproveOrderRequest`](src/main/java/umastar/dto/request/ApproveOrderRequest.java) | Yêu cầu duyệt đơn ({@code POST /api/v1/orders/{id}/approve}): báo giá (lớn hơn 0, tối đa 2 chữ số thập phân) kèm mã tiền tệ 3 chữ cái (được cắt khoảng trắng và viết hoa), và hai người phụ trách. Vai trò và trạng thái của hai người này do service kiểm tra. |
| `umastar.dto.request` | `record` | [`AssignOrderRequest`](src/main/java/umastar/dto/request/AssignOrderRequest.java) | Yêu cầu phân công lại người phụ trách đơn ({@code PATCH /api/v1/orders/{id}/assign}). Chỉ đổi người được gửi lên; phải gửi ít nhất một trong hai (kiểm tra ở service). Vai trò và trạng thái của người được phân công do service kiểm tra. |
| `umastar.dto.request` | `record` | [`CancelOrderRequest`](src/main/java/umastar/dto/request/CancelOrderRequest.java) | Yêu cầu hủy đơn vận chuyển ({@code POST /api/v1/orders/{id}/cancel}); lý do là bắt buộc. |
| `umastar.dto.request` | `record` | [`CancelTripRequest`](src/main/java/umastar/dto/request/CancelTripRequest.java) | Yêu cầu hủy chuyến ({@code POST /api/v1/trips/{id}/cancel}); lý do là bắt buộc. |
| `umastar.dto.request` | `record` | [`ChangePasswordRequest`](src/main/java/umastar/dto/request/ChangePasswordRequest.java) | Yêu cầu đổi mật khẩu của người đang đăng nhập. Mật khẩu hiện tại chỉ kiểm tra "có nhập" (tài khoản cũ có thể có mật khẩu không theo chính sách mới); mật khẩu mới phải đạt chính sách chung. Cả hai giữ nguyên, không cắt khoảng trắng và không bao giờ được ghi ra log. |
| `umastar.dto.request` | `record` | [`ConfirmHandoverRequest`](src/main/java/umastar/dto/request/ConfirmHandoverRequest.java) | Khách hàng xác nhận biên bản bàn giao ({@code POST /api/v1/handovers/{id}/confirm}); đánh giá {@code rating} 1–5 và {@code feedback} đều tùy chọn. |
| `umastar.dto.request` | `record` | [`CreateCityRequest`](src/main/java/umastar/dto/request/CreateCityRequest.java) | Yêu cầu tạo thành phố ({@code POST /api/v1/admin/cities}). {@code timezone} là múi giờ IANA (VD: Asia/Ho_Chi_Minh), được kiểm tra ở tầng service. |
| `umastar.dto.request` | `record` | [`CreateCountryRequest`](src/main/java/umastar/dto/request/CreateCountryRequest.java) | Yêu cầu tạo quốc gia ({@code POST /api/v1/admin/countries}). Mã quốc gia được cắt khoảng trắng và tự viết hoa trước khi kiểm tra ({@code vn} thành {@code VN}). {@code homeCountry} và {@code partner} mặc định {@code false} nếu không gửi. |
| `umastar.dto.request` | `record` | [`CreateHandoverRequest`](src/main/java/umastar/dto/request/CreateHandoverRequest.java) | Lập biên bản bàn giao khi chuyến đã đến điểm đích ({@code POST /api/v1/trips/{id}/handover}). {@code signatureUrl} là ảnh chữ ký người nhận và {@code photoUrl} là ảnh bàn giao, cả hai phải do API upload của hệ thống sinh ra ({@code /api/v1/files/upload} với loại SIGNATURE / IMAGE). {@code handoverLocation} bỏ trống thì lấy tên điểm đích của chuyến. |
| `umastar.dto.request` | `record` | [`CreateHorseConditionRequest`](src/main/java/umastar/dto/request/CreateHorseConditionRequest.java) | Ghi một bản nhật ký sức khỏe cho một con ngựa trên chuyến ({@code POST /api/v1/trips/{id}/horse-conditions}). {@code note} bắt buộc khi tình trạng khác {@code STABLE} (kiểm tra ở service); {@code photoUrls} là URL ảnh đã tải lên qua {@code POST /api/v1/files/upload}, tối đa 5 ảnh. Chuỗi rỗng được chuẩn hóa về {@code null}. |
| `umastar.dto.request` | `record` | [`CreateHorseRequest`](src/main/java/umastar/dto/request/CreateHorseRequest.java) | Yêu cầu đăng ký ngựa mới ({@code POST /api/v1/horses}); ngựa thuộc về khách hàng đang đăng nhập. Số microchip gồm đúng 15 chữ số (chuẩn ISO 11784/11785), được cắt khoảng trắng đầu/cuối; ngày sinh không ở tương lai và tuổi tối đa 40; cân nặng từ 100 đến 1000 kg. |
| `umastar.dto.request` | `record` | [`CreateIncidentRequest`](src/main/java/umastar/dto/request/CreateIncidentRequest.java) | Báo cáo sự cố trên chuyến ({@code POST /api/v1/trips/{id}/incidents}). Chỉ nhận các loại do người thực hiện báo (không nhận {@code ROUTE_DEVIATION}, {@code UNEXPECTED_STOP} vì hệ thống tự phát hiện từ GPS); {@code HORSE_MEDICAL} bắt buộc {@code horseId}. Tọa độ tùy chọn nhưng phải đi cùng nhau; bỏ trống thì lấy vị trí GPS cuối của chuyến (nếu có). |
| `umastar.dto.request` | `record` | [`CreateOrderHorseRequest`](src/main/java/umastar/dto/request/CreateOrderHorseRequest.java) | Thông tin từng con ngựa trong yêu cầu đặt đơn vận chuyển (kèm 1–5 ảnh minh chứng đã tải lên). |
| `umastar.dto.request` | `record` | [`CreateOrderRequest`](src/main/java/umastar/dto/request/CreateOrderRequest.java) | Yêu cầu tạo đơn vận chuyển mới ({@code POST /api/v1/orders}). Loại đơn (nội địa/quốc tế) và mã đơn do hệ thống tự gán. |
| `umastar.dto.request` | `record` | [`CreateRegulationRequest`](src/main/java/umastar/dto/request/CreateRegulationRequest.java) | Yêu cầu tạo quy định kiểm dịch ({@code POST /api/v1/regulations}). {@code cityId} để trống nghĩa là quy định áp dụng toàn quốc. {@code requiredDocTypes} phải có ít nhất một loại (kiểm tra ở tầng service để trả mã lỗi riêng REGULATION_DOCS_REQUIRED). {@code quarantineDays} và {@code effectiveDate} là tùy chọn; ngày sai định dạng hoặc không có thật (VD 2026-02-30) bị từ chối ngay khi đọc JSON. |
| `umastar.dto.request` | `record` | [`CreateRouteChangeRequest`](src/main/java/umastar/dto/request/CreateRouteChangeRequest.java) | Đề xuất đổi lộ trình từ một sự cố ({@code POST /api/v1/incidents/{id}/route-change}). {@code extraCost} bỏ trống nghĩa là không phát sinh chi phí (0); {@code newEta} phải ở tương lai. |
| `umastar.dto.request` | `record` | [`CreateTripAssignmentRequest`](src/main/java/umastar/dto/request/CreateTripAssignmentRequest.java) | Yêu cầu phân công một người vào chuyến ({@code POST /api/v1/trips/{id}/assignments}). Vai trò phân công phải khớp với vai trò tài khoản của người được chọn: {@code DRIVER} cần tài khoản {@code DRIVER}, {@code ESCORT} cần tài khoản {@code ESCORT}. |
| `umastar.dto.request` | `record` | [`CreateTripRequest`](src/main/java/umastar/dto/request/CreateTripRequest.java) | Yêu cầu tạo chuyến cho một đơn ({@code POST /api/v1/orders/{orderId}/trips}); cũng là nội dung của {@code PUT /api/v1/trips/{id}} (thay thế toàn bộ). {@code flightNumber} chỉ dành cho chặng đường không. Các quy tắc cần ngữ cảnh (xe sẵn sàng, đủ sức chứa, không trùng lịch, thời gian không ở quá khứ, {@code plannedEnd > plannedStart}) do service kiểm tra. |
| `umastar.dto.request` | `record` | [`CreateTripStatusLogRequest`](src/main/java/umastar/dto/request/CreateTripStatusLogRequest.java) | Báo cáo một mốc lộ trình ({@code POST /api/v1/trips/{id}/status-logs}). Chỉ nhận {@code ARRIVED_STOP} (đã đến điểm dừng) và {@code CUSTOMS_CLEARED} (đã thông quan tại điểm dừng hải quan); {@code DEPARTED} do API bắt đầu chuyến ghi, {@code DELIVERED} do bàn giao ghi. {@code reportedAt} bỏ trống nghĩa là báo tại thời điểm hiện tại. Tọa độ tùy chọn nhưng phải đi cùng nhau. |
| `umastar.dto.request` | `record` | [`CreateUserRequest`](src/main/java/umastar/dto/request/CreateUserRequest.java) | Yêu cầu tạo tài khoản nhân viên do Logistics Manager thực hiện ({@code POST /api/v1/users}). |
| `umastar.dto.request` | `record` | [`CreateVehicleRequest`](src/main/java/umastar/dto/request/CreateVehicleRequest.java) | Yêu cầu tạo phương tiện ({@code POST /api/v1/vehicles}). Phương tiện mới luôn ở trạng thái {@code AVAILABLE}. Biển số / mã được cắt khoảng trắng và viết hoa để việc kiểm tra trùng không phụ thuộc hoa thường. |
| `umastar.dto.request` | `record` | [`DecideRouteChangeRequest`](src/main/java/umastar/dto/request/DecideRouteChangeRequest.java) | Quyết định về yêu cầu đổi lộ trình. Duyệt: ghi chú tùy chọn; từ chối ({@code /reject}): {@code decisionNote} bắt buộc. |
| `umastar.dto.request` | `record` | [`ForgotPasswordRequest`](src/main/java/umastar/dto/request/ForgotPasswordRequest.java) | Yêu cầu gửi hướng dẫn đặt lại mật khẩu qua email. Email được cắt khoảng trắng và viết thường. |
| `umastar.dto.request` | `record` | [`LoginRequest`](src/main/java/umastar/dto/request/LoginRequest.java) | Yêu cầu đăng nhập. Chỉ kiểm tra "có nhập" và độ dài tối đa, KHÔNG kiểm tra chính sách mật khẩu hay định dạng email: tài khoản cũ có thể có mật khẩu không theo chính sách mới, và không muốn tiết lộ quy tắc cho kẻ dò mật khẩu. Email được cắt khoảng trắng và viết thường; mật khẩu giữ nguyên và không bao giờ ghi ra log. |
| `umastar.dto.request` | `record` | [`RefreshTokenRequest`](src/main/java/umastar/dto/request/RefreshTokenRequest.java) | Yêu cầu làm mới phiên đăng nhập bằng refresh token nhận được lúc đăng nhập (hoặc lần làm mới trước). Token được cắt khoảng trắng hai đầu (do sao chép/dán) và không bao giờ được ghi ra log. |
| `umastar.dto.request` | `record` | [`RegisterRequest`](src/main/java/umastar/dto/request/RegisterRequest.java) | Yêu cầu đăng ký tài khoản khách hàng (CLB hoặc cá nhân chủ ngựa). Dữ liệu được chuẩn hóa ngay khi tạo đối tượng: cắt khoảng trắng hai đầu, email viết thường, số điện thoại rỗng thành {@code null}. Riêng mật khẩu giữ nguyên, không bao giờ bị cắt hay ghi ra log. |
| `umastar.dto.request` | `record` | [`RejectOrderRequest`](src/main/java/umastar/dto/request/RejectOrderRequest.java) | Yêu cầu từ chối đơn ({@code POST /api/v1/orders/{id}/reject}); lý do là bắt buộc để khách hàng biết vì sao. |
| `umastar.dto.request` | `record` | [`ReorderStopsRequest`](src/main/java/umastar/dto/request/ReorderStopsRequest.java) | Thứ tự mới của các điểm dừng ({@code PATCH /api/v1/trips/{id}/stops/reorder}): phải liệt kê đúng một lần mọi điểm dừng hiện có của chuyến. Vì giờ đến dự kiến phải tăng dần theo thứ tự điểm dừng, đổi thứ tự thường kéo theo đổi giờ: mỗi phần tử có thể kèm giờ đến / giờ rời mới (bỏ trống thì giữ nguyên giờ hiện tại). |
| `umastar.dto.request` | `record` | [`ResetPasswordRequest`](src/main/java/umastar/dto/request/ResetPasswordRequest.java) | Yêu cầu đặt lại mật khẩu bằng token nhận từ email quên mật khẩu. Token được cắt khoảng trắng hai đầu; mật khẩu mới giữ nguyên và bị che khi ghi log. |
| `umastar.dto.request` | `record` | [`ReviewDocumentRequest`](src/main/java/umastar/dto/request/ReviewDocumentRequest.java) | Yêu cầu cập nhật kết quả duyệt giấy tờ ({@code PATCH /api/v1/documents/{id}/review}). {@code rejectReason} bắt buộc khi {@code decision = REJECTED} (kiểm tra ở service) và bị bỏ qua khi duyệt. |
| `umastar.dto.request` | `record` | [`SubmitDocumentRequest`](src/main/java/umastar/dto/request/SubmitDocumentRequest.java) | Yêu cầu nộp giấy tờ lên cơ quan chức năng ({@code PATCH /api/v1/documents/{id}/submit}): bắt buộc cơ quan và mã hồ sơ do cơ quan cấp. |
| `umastar.dto.request` | `record` | [`TripStopRequest`](src/main/java/umastar/dto/request/TripStopRequest.java) | Nội dung một điểm dừng ({@code POST /api/v1/trips/{id}/stops}; cũng là nội dung của {@code PUT .../stops/{stopId}}, thay thế toàn bộ). {@code sequenceNo} (tùy chọn) chỉ dùng khi thêm: vị trí chèn từ 1 tới số điểm dừng hiện có + 1; không gửi thì ORIGIN vào đầu, DESTINATION vào cuối, các loại khác vào cuối (hoặc ngay trước DESTINATION nếu đã có). Khi sửa, vị trí bị bỏ qua (dùng {@code reorder}). Vĩ độ và kinh độ phải gửi cùng nhau. Các quy tắc liên quan tới cả chuyến (thứ tự, giờ đến tăng dần trong khoảng chuyến, đầu ORIGIN / cuối DESTINATION) do service kiểm tra. |
| `umastar.dto.request` | `record` | [`UpdateCityRequest`](src/main/java/umastar/dto/request/UpdateCityRequest.java) | Yêu cầu cập nhật toàn bộ thông tin thành phố ({@code PUT /api/v1/admin/cities/{id}}). Không đổi được quốc gia của thành phố. {@code active} bắt buộc: gửi {@code true} để kích hoạt lại thành phố đã bị vô hiệu hóa (xóa mềm). |
| `umastar.dto.request` | `record` | [`UpdateCountryRequest`](src/main/java/umastar/dto/request/UpdateCountryRequest.java) | Yêu cầu cập nhật toàn bộ thông tin quốc gia ({@code PUT /api/v1/admin/countries/{id}}). {@code active} bắt buộc: gửi {@code true} để kích hoạt lại một quốc gia đã bị vô hiệu hóa (xóa mềm). |
| `umastar.dto.request` | `record` | [`UpdateCustomerProfileRequest`](src/main/java/umastar/dto/request/UpdateCustomerProfileRequest.java) | Yêu cầu cập nhật hồ sơ khách hàng ({@code PUT /api/v1/customers/profile}). Thay thế toàn bộ các trường hồ sơ: {@code taxCode}, {@code address} và {@code countryId} để trống nghĩa là xóa giá trị cũ. Họ tên và số điện thoại cá nhân sửa ở {@code PUT /api/v1/profile}; loại khách hàng chọn lúc đăng ký nên không đổi ở đây. Mã số thuế được cắt khoảng trắng và viết hoa; chấp nhận chữ, số, dấu cách, {@code . - /} (4–50 ký tự) vì khách có thể ở nước ngoài. |
| `umastar.dto.request` | `record` | [`UpdateFinalCostRequest`](src/main/java/umastar/dto/request/UpdateFinalCostRequest.java) | Chốt chi phí thực tế của đơn ({@code PATCH /api/v1/orders/{id}/final-cost}), cùng đơn vị tiền tệ với đơn. |
| `umastar.dto.request` | `record` | [`UpdateHorseRequest`](src/main/java/umastar/dto/request/UpdateHorseRequest.java) | Yêu cầu cập nhật toàn bộ thông tin ngựa ({@code PUT /api/v1/horses/{id}}); các trường không bắt buộc để trống nghĩa là xóa giá trị cũ. Số microchip gồm đúng 15 chữ số (chuẩn ISO 11784/11785), được cắt khoảng trắng đầu/cuối; ngày sinh không ở tương lai và tuổi tối đa 40; cân nặng từ 100 đến 1000 kg. |
| `umastar.dto.request` | `record` | [`UpdateIncidentStatusRequest`](src/main/java/umastar/dto/request/UpdateIncidentStatusRequest.java) | Đổi trạng thái sự cố ({@code PATCH /api/v1/incidents/{id}/status}): {@code OPEN → HANDLING → RESOLVED}. Đóng sự cố ({@code RESOLVED}) bắt buộc {@code resolutionNote}. |
| `umastar.dto.request` | `record` | [`UpdateProfileRequest`](src/main/java/umastar/dto/request/UpdateProfileRequest.java) | Yêu cầu cập nhật hồ sơ cá nhân ({@code PUT /api/v1/profile}). Không chứa {@code email} và {@code role} nên người dùng không thể tự thay đổi hai trường này. |
| `umastar.dto.request` | `record` | [`UpdateRegulationRequest`](src/main/java/umastar/dto/request/UpdateRegulationRequest.java) | Yêu cầu cập nhật toàn bộ quy định ({@code PUT /api/v1/regulations/{id}}); cùng quy tắc với tạo mới. {@code active} bắt buộc: gửi {@code true} để kích hoạt lại quy định đã bị vô hiệu hóa (xóa mềm). |
| `umastar.dto.request` | `record` | [`UpdateTripLocationRequest`](src/main/java/umastar/dto/request/UpdateTripLocationRequest.java) | Vị trí GPS hiện tại của chuyến ({@code POST /api/v1/trips/{id}/location}). Tốc độ và hướng là tùy chọn. |
| `umastar.dto.request` | `record` | [`UpdateUserStatusRequest`](src/main/java/umastar/dto/request/UpdateUserStatusRequest.java) | Yêu cầu cập nhật trạng thái tài khoản nhân viên ({@code PATCH /api/v1/users/{id}/status}). |
| `umastar.dto.request` | `record` | [`UpdateVehicleRequest`](src/main/java/umastar/dto/request/UpdateVehicleRequest.java) | Yêu cầu cập nhật toàn bộ thông tin phương tiện ({@code PUT /api/v1/vehicles/{id}}). {@code status} chỉ được đổi qua lại giữa {@code AVAILABLE} và {@code MAINTENANCE}; {@code IN_USE} do hệ thống tự cập nhật theo chuyến nên không được đặt thủ công (kiểm tra ở tầng service). |
| `umastar.dto.request` | `record` | [`UploadDocumentRequest`](src/main/java/umastar/dto/request/UploadDocumentRequest.java) | Các trường văn bản gửi kèm file khi tải giấy tờ lên ({@code POST /api/v1/documents/{id}/upload}, multipart/form-data; file ở phần {@code file}). Ngày theo định dạng {@code yyyy-MM-dd}. Các quy tắc cần ngữ cảnh (ngày cấp không ở tương lai, hết hạn sau ngày cấp và còn hạn tới ngày đến dự kiến, giấy tờ {@code OTHER} phải có mô tả) do service kiểm tra. |
| `umastar.dto.response` | `record` | [`AuthResponse`](src/main/java/umastar/dto/response/AuthResponse.java) | Bộ token trả về sau khi đăng nhập (và sau này khi làm mới token). {@code expiresIn} là thời gian sống của accessToken tính bằng giây. refreshToken chỉ xuất hiện ĐÚNG MỘT LẦN ở đây: DB chỉ lưu hash nên hệ thống không thể cấp lại bản gốc. |
| `umastar.dto.response` | `record` | [`CityDetailResponse`](src/main/java/umastar/dto/response/CityDetailResponse.java) | Thông tin đầy đủ của thành phố dành cho màn hình quản trị (gồm quốc gia và trạng thái hoạt động). |
| `umastar.dto.response` | `record` | [`CityResponse`](src/main/java/umastar/dto/response/CityResponse.java) | Thông tin thành phố trả về cho FE khi chọn điểm đi/đến. {@code timezone} là múi giờ IANA (VD: Asia/Ho_Chi_Minh) để hiển thị giờ địa phương. |
| `umastar.dto.response` | `record` | [`CostReportResponse`](src/main/java/umastar/dto/response/CostReportResponse.java) | Báo cáo chi phí: so sánh giá báo ({@code quotedPrice}) với chi phí thực tế ({@code actualCost}) và chi phí phát sinh đã duyệt ({@code extraCost} của các yêu cầu đổi lộ trình APPROVED) của các đơn đã giao (DELIVERED / COMPLETED) trong khoảng ngày, tính theo lần bàn giao muộn nhất của đơn. Gom theo loại tiền; chênh lệch ({@code variance = actual - quoted}) chỉ tính trên các đơn đã chốt chi phí thực tế, còn chi phí phát sinh tính trên mọi đơn đã giao trong khoảng. |
| `umastar.dto.response` | `record` | [`CountryDetailResponse`](src/main/java/umastar/dto/response/CountryDetailResponse.java) | Thông tin đầy đủ của quốc gia dành cho màn hình quản trị (gồm cờ nội bộ và trạng thái hoạt động). |
| `umastar.dto.response` | `record` | [`CountryResponse`](src/main/java/umastar/dto/response/CountryResponse.java) | Thông tin quốc gia trả về cho FE khi chọn điểm đi/đến (không chứa danh sách thành phố hay cờ nội bộ). |
| `umastar.dto.response` | `record` | [`CustomerResponse`](src/main/java/umastar/dto/response/CustomerResponse.java) | Hồ sơ khách hàng trả ra cho API: gộp thông tin tài khoản ({@code fullName}, {@code email}, {@code phone}) với thông tin tổ chức. {@code country} là {@code null} khi khách chưa chọn quốc gia. |
| `umastar.dto.response` | `record` | [`DocumentReminderResponse`](src/main/java/umastar/dto/response/DocumentReminderResponse.java) | Kết quả nhắc khách bổ sung giấy tờ: số giấy tờ chưa nộp ({@code missingCount}) và bị từ chối chờ nộp lại ({@code rejectedCount}) đã được nhắc. |
| `umastar.dto.response` | `record` | [`DocumentReviewResponse`](src/main/java/umastar/dto/response/DocumentReviewResponse.java) | Kết quả duyệt một giấy tờ, kèm trạng thái hiện tại của đơn để giao diện biết đơn đã tự chuyển sang READY (đủ 100% giấy tờ được duyệt) hay vẫn đang DOC_PROCESSING. |
| `umastar.dto.response` | `record` | [`ErrorResponse`](src/main/java/umastar/dto/response/ErrorResponse.java) | - |
| `umastar.dto.response` | `record` | [`FileUploadResponse`](src/main/java/umastar/dto/response/FileUploadResponse.java) | Kết quả tải tệp / ảnh lên thành công. {@code url} là URL Cloudinary ({@code https://res.cloudinary.com/...}) hoặc đường dẫn lưu nội bộ để gắn vào đơn/hồ sơ/nhật ký. |
| `umastar.dto.response` | `record` | [`FinalCostResponse`](src/main/java/umastar/dto/response/FinalCostResponse.java) | Kết quả chốt chi phí thực tế của đơn, đặt cạnh giá báo ({@code quotedPrice}) để đối chiếu. |
| `umastar.dto.response` | `record` | [`HandoverResponse`](src/main/java/umastar/dto/response/HandoverResponse.java) | Biên bản bàn giao của một chuyến, kèm trạng thái xác nhận / đánh giá của khách và trạng thái đơn hiện tại. |
| `umastar.dto.response` | `record` | [`HorseConditionResponse`](src/main/java/umastar/dto/response/HorseConditionResponse.java) | Một bản nhật ký sức khỏe của một con ngựa trên chuyến, kèm người ghi và ảnh minh chứng. |
| `umastar.dto.response` | `record` | [`HorseDocumentsResponse`](src/main/java/umastar/dto/response/HorseDocumentsResponse.java) | Checklist giấy tờ của một con ngựa trong đơn. {@code missingDocTypes} là các loại giấy tờ còn {@code MISSING} (chưa nộp lần nào); giấy tờ bị từ chối vẫn nằm trong {@code documents} với {@code approvalStatus = REJECTED} và {@code rejectReason}. {@code complete} là {@code true} khi mọi giấy tờ đã được duyệt (hoặc ngựa không cần giấy tờ nào). |
| `umastar.dto.response` | `record` | [`HorseResponse`](src/main/java/umastar/dto/response/HorseResponse.java) | Thông tin ngựa trả ra cho API; kèm chủ sở hữu ({@code customerId}, {@code ownerName}) để nhân viên biết ngựa của ai. |
| `umastar.dto.response` | `record` | [`IncidentResponse`](src/main/java/umastar/dto/response/IncidentResponse.java) | Một sự cố của chuyến, kèm chuyến/đơn liên quan, ngựa (nếu có), người báo và kết quả xử lý. |
| `umastar.dto.response` | `record` | [`LegalDocumentResponse`](src/main/java/umastar/dto/response/LegalDocumentResponse.java) | Một giấy tờ pháp lý của một ngựa trong đơn. Các trường thông tin giấy tờ, cơ quan, người tải lên/xác minh và thời điểm là null cho tới khi giấy tờ đi qua bước tương ứng (giấy tờ {@code MISSING} chưa có gì ngoài loại giấy tờ). Chỉ trả tên người tải lên/xác minh (không trả email) vì khách hàng cũng xem được. |
| `umastar.dto.response` | `record` | [`MarkAllReadResponse`](src/main/java/umastar/dto/response/MarkAllReadResponse.java) | Kết quả đánh dấu đã đọc tất cả: {@code updatedCount} là số thông báo thực sự vừa chuyển từ chưa đọc sang đã đọc. |
| `umastar.dto.response` | `record` | [`MessageResponse`](src/main/java/umastar/dto/response/MessageResponse.java) | Phản hồi thông báo văn bản thống nhất cho các thao tác không trả dữ liệu chi tiết. |
| `umastar.dto.response` | `record` | [`MyTripDetailResponse`](src/main/java/umastar/dto/response/MyTripDetailResponse.java) | Chi tiết một chuyến dành cho Tài xế / Escort được phân công: lịch trình, điểm dừng theo thứ tự, ngựa của đơn (kèm số chuồng) và đồng đội. {@code cancelReason} chỉ có khi chuyến đã hủy. Danh sách ngựa là toàn bộ ngựa của đơn chứa chuyến. |
| `umastar.dto.response` | `record` | [`MyTripSummaryResponse`](src/main/java/umastar/dto/response/MyTripSummaryResponse.java) | Một chuyến trong danh sách "chuyến của tôi" của Tài xế / Escort. {@code myRole} là vai trò của chính người xem trên chuyến; {@code confirmed=false} nghĩa là kế hoạch chưa được chốt và còn có thể đổi. {@code horseCount} là số ngựa của đơn chứa chuyến. |
| `umastar.dto.response` | `record` | [`NotificationResponse`](src/main/java/umastar/dto/response/NotificationResponse.java) | Một thông báo của người dùng đang đăng nhập; {@code orderId} / {@code tripId} là {@code null} khi không gắn với đơn hay chuyến. |
| `umastar.dto.response` | `record` | [`OnTimeDeliveryReportResponse`](src/main/java/umastar/dto/response/OnTimeDeliveryReportResponse.java) | Báo cáo giao đúng hạn (on-time delivery): các chuyến DELIVERED có giờ kết thúc thực tế trong khoảng ngày. Chuyến đúng hạn khi {@code actualEnd ≤ plannedEnd + toleranceMinutes}; chuyến không có {@code plannedEnd} không xét ({@code deliveredTrips - scheduledTrips}). {@code onTimeRatePercent} là {@code null} khi không có chuyến nào để xét; độ trễ tính theo phút so với {@code plannedEnd} (không trừ dung sai) và chỉ trên các chuyến trễ. |
| `umastar.dto.response` | `record` | [`OrderDocumentChecklistResponse`](src/main/java/umastar/dto/response/OrderDocumentChecklistResponse.java) | Checklist giấy tờ của cả đơn, nhóm theo ngựa. Các bộ đếm tính trên toàn đơn: {@code missingCount} là số giấy tờ chưa nộp lần nào, {@code rejectedCount} là số giấy tờ đang bị từ chối chờ nộp lại. {@code complete} là {@code true} khi mọi giấy tờ đã được duyệt (hoặc đơn không cần giấy tờ nào). |
| `umastar.dto.response` | `record` | [`OrderHorseResponse`](src/main/java/umastar/dto/response/OrderHorseResponse.java) | Chi tiết một con ngựa trong đơn vận chuyển (gồm ghi chú và danh sách ảnh minh chứng trước vận chuyển). |
| `umastar.dto.response` | `record` | [`OrderPlaceResponse`](src/main/java/umastar/dto/response/OrderPlaceResponse.java) | Thông tin một đầu tuyến (điểm đi hoặc điểm đến) của đơn vận chuyển. |
| `umastar.dto.response` | `record` | [`OrderResponse`](src/main/java/umastar/dto/response/OrderResponse.java) | Chi tiết đầy đủ của một đơn vận chuyển (gồm danh sách ngựa và ảnh minh chứng). Các trường báo giá, duyệt, từ chối, hủy và người phụ trách ({@code specialist}, {@code coordinator}, {@code assignedAt}) là null cho tới khi đơn đi qua bước tương ứng. |
| `umastar.dto.response` | `record` | [`OrderSummaryResponse`](src/main/java/umastar/dto/response/OrderSummaryResponse.java) | Một dòng trong danh sách đơn: thông tin chính để duyệt nhanh; ngựa và ảnh chỉ có ở chi tiết đơn. |
| `umastar.dto.response` | `record` | [`OrderTrackingResponse`](src/main/java/umastar/dto/response/OrderTrackingResponse.java) | Theo dõi cả đơn: trạng thái đơn và tình hình từng chuyến theo thứ tự chặng. |
| `umastar.dto.response` | `record` | [`PageResponse`](src/main/java/umastar/dto/response/PageResponse.java) | - |
| `umastar.dto.response` | `record` | [`RegisterResponse`](src/main/java/umastar/dto/response/RegisterResponse.java) | Kết quả đăng ký thành công. Không chứa mật khẩu hay hash. Người dùng đăng nhập ở bước tiếp theo. |
| `umastar.dto.response` | `record` | [`RegulationResponse`](src/main/java/umastar/dto/response/RegulationResponse.java) | Thông tin quy định kiểm dịch. {@code cityId/cityName} là null khi quy định áp dụng toàn quốc. |
| `umastar.dto.response` | `record` | [`RevenueReportResponse`](src/main/java/umastar/dto/response/RevenueReportResponse.java) | Báo cáo doanh thu: tổng {@code quotedPrice} của các đơn COMPLETED hoàn tất trong khoảng ngày (tính theo lần khách xác nhận bàn giao muộn nhất của đơn), gom theo {@code groupBy} và theo loại tiền ({@code currency}). Các loại tiền khác nhau không bao giờ bị cộng chung. Đơn chưa có {@code quotedPrice} vẫn được đếm vào {@code orderCount} nhưng đóng góp 0 vào doanh thu. |
| `umastar.dto.response` | `record` | [`RouteChangeResponse`](src/main/java/umastar/dto/response/RouteChangeResponse.java) | Yêu cầu đổi lộ trình khẩn cấp và kết quả duyệt (nếu đã xử lý). |
| `umastar.dto.response` | `record` | [`SummaryReportResponse`](src/main/java/umastar/dto/response/SummaryReportResponse.java) | Tổng quan cho Manager: số đơn / chuyến theo trạng thái hiện tại (mọi trạng thái đều có mặt, giá trị 0 nếu không có), sự cố đang mở, đề xuất đổi lộ trình chờ duyệt và kết quả 30 ngày gần nhất (kể cả hôm nay). |
| `umastar.dto.response` | `record` | [`TrackingIncidentResponse`](src/main/java/umastar/dto/response/TrackingIncidentResponse.java) | Sự cố / cảnh báo đang mở ({@code OPEN}, {@code HANDLING}) của chuyến, hiển thị trên màn hình theo dõi. |
| `umastar.dto.response` | `record` | [`TrackingPointResponse`](src/main/java/umastar/dto/response/TrackingPointResponse.java) | Một điểm trên hành trình đã đi của chuyến (dùng để vẽ đường đi trên bản đồ). |
| `umastar.dto.response` | `record` | [`TripAssignmentResponse`](src/main/java/umastar/dto/response/TripAssignmentResponse.java) | Một phân công Tài xế / Escort trên chuyến. {@code assignedByName} là null nếu không xác định được người phân công. |
| `umastar.dto.response` | `record` | [`TripHorseResponse`](src/main/java/umastar/dto/response/TripHorseResponse.java) | Con ngựa mà đội vận chuyển cần chăm sóc trên chuyến, kèm số chuồng và các ghi chú chăm sóc của đơn. |
| `umastar.dto.response` | `record` | [`TripLocationResponse`](src/main/java/umastar/dto/response/TripLocationResponse.java) | Kết quả ghi nhận vị trí. {@code historyRecorded} cho biết điểm này có được lưu vào lịch sử di chuyển không (xe chưa đi đủ xa và chưa đủ lâu thì chỉ cập nhật vị trí hiện tại). {@code alerts} là các cảnh báo tự động vừa được phát do lần cập nhật này. |
| `umastar.dto.response` | `record` | [`TripResponse`](src/main/java/umastar/dto/response/TripResponse.java) | Một chuyến của đơn vận chuyển. Các trường thực tế ({@code actualStart}, {@code actualEnd}), xác nhận và hủy là null cho tới khi chuyến đi qua bước tương ứng. |
| `umastar.dto.response` | `record` | [`TripStatusLogResponse`](src/main/java/umastar/dto/response/TripStatusLogResponse.java) | Một mốc lộ trình đã ghi, kèm trạng thái mới của điểm dừng và của chuyến sau khi báo cáo ({@code manual=true} nghĩa là Coordinator nhập thay người thực hiện). |
| `umastar.dto.response` | `record` | [`TripStopResponse`](src/main/java/umastar/dto/response/TripStopResponse.java) | Một điểm dừng của chuyến, theo thứ tự {@code sequenceNo} (liên tục từ 1). Các mốc thực tế là null cho tới khi chuyến chạy tới điểm dừng này. |
| `umastar.dto.response` | `record` | [`TripTeammateResponse`](src/main/java/umastar/dto/response/TripTeammateResponse.java) | Đồng đội cùng được phân công trên chuyến (để Tài xế / Escort liên lạc với nhau). |
| `umastar.dto.response` | `record` | [`TripTrackingResponse`](src/main/java/umastar/dto/response/TripTrackingResponse.java) | Toàn cảnh theo dõi một chuyến: vị trí GPS cuối, điểm dừng, nhật ký mốc, hành trình đã đi, cảnh báo đang mở và tóm tắt sức khỏe ngựa (bản ghi mới nhất của từng con). {@code path} theo thứ tự thời gian tăng dần; {@code pathTruncated = true} nghĩa là chuyến có nhiều điểm hơn mức trả về nên chỉ gồm các điểm mới nhất. |
| `umastar.dto.response` | `record` | [`TripVehicleResponse`](src/main/java/umastar/dto/response/TripVehicleResponse.java) | Tóm tắt phương tiện của một chuyến. |
| `umastar.dto.response` | `record` | [`UnreadCountResponse`](src/main/java/umastar/dto/response/UnreadCountResponse.java) | Số thông báo chưa đọc của người dùng đang đăng nhập (dùng cho chấm đỏ trên chuông). |
| `umastar.dto.response` | `record` | [`UserResponse`](src/main/java/umastar/dto/response/UserResponse.java) | Thông tin người dùng trả ra cho API hồ sơ cá nhân và quản lý tài khoản (không chứa thông tin nhạy cảm). |
| `umastar.dto.response` | `record` | [`UserSummaryResponse`](src/main/java/umastar/dto/response/UserSummaryResponse.java) | Thông tin tóm tắt của người dùng trả về cho FE (không có mật khẩu hay trạng thái bảo mật). |
| `umastar.dto.response` | `record` | [`VehicleResponse`](src/main/java/umastar/dto/response/VehicleResponse.java) | Thông tin phương tiện trả về cho màn hình điều phối. |
| `umastar.entity` | `class` | [`BaseEntity`](src/main/java/umastar/entity/BaseEntity.java) | `@MappedSuperclass`, `@Getter`, `@Setter` |
| `umastar.entity` | `class` | [`City`](src/main/java/umastar/entity/City.java) | `@Entity`, `@Table`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`Country`](src/main/java/umastar/entity/Country.java) | `@Entity`, `@Table`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`Customer`](src/main/java/umastar/entity/Customer.java) | `@Entity`, `@Table`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`Handover`](src/main/java/umastar/entity/Handover.java) | `@Entity`, `@Table`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`Horse`](src/main/java/umastar/entity/Horse.java) | `@Entity`, `@Table`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`HorseConditionLog`](src/main/java/umastar/entity/HorseConditionLog.java) | `@Entity`, `@Table`, `@Index`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`Incident`](src/main/java/umastar/entity/Incident.java) | `@Entity`, `@Table`, `@Index`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`LegalDocument`](src/main/java/umastar/entity/LegalDocument.java) | `@Entity`, `@Table`, `@Index`, `@Index`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`Notification`](src/main/java/umastar/entity/Notification.java) | `@Entity`, `@Table`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`OrderHorse`](src/main/java/umastar/entity/OrderHorse.java) | `@Entity`, `@Table`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`RefreshToken`](src/main/java/umastar/entity/RefreshToken.java) | `@Entity`, `@Table`, `@Index`, `@Index`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`Regulation`](src/main/java/umastar/entity/Regulation.java) | `@Entity`, `@Table`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`RouteChangeRequest`](src/main/java/umastar/entity/RouteChangeRequest.java) | `@Entity`, `@Table`, `@Index`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`TransportOrder`](src/main/java/umastar/entity/TransportOrder.java) | `@Entity`, `@Table`, `@Index`, `@Index`, `@Index`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`Trip`](src/main/java/umastar/entity/Trip.java) | `@Entity`, `@Table`, `@Index`, `@Index`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`TripAssignment`](src/main/java/umastar/entity/TripAssignment.java) | `@Entity`, `@Table`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`TripLocationLog`](src/main/java/umastar/entity/TripLocationLog.java) | `@Entity`, `@Table`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`TripStatusLog`](src/main/java/umastar/entity/TripStatusLog.java) | `@Entity`, `@Table`, `@Index`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`TripStop`](src/main/java/umastar/entity/TripStop.java) | `@Entity`, `@Table`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`User`](src/main/java/umastar/entity/User.java) | `@Entity`, `@Table`, `@UniqueConstraint`, `@UniqueConstraint`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.entity` | `class` | [`Vehicle`](src/main/java/umastar/entity/Vehicle.java) | `@Entity`, `@Table`, `@Getter @Setter @NoArgsConstructor` |
| `umastar.enums` | `enum` | [`ApprovalStatus`](src/main/java/umastar/enums/ApprovalStatus.java) | - |
| `umastar.enums` | `enum` | [`AssignmentRole`](src/main/java/umastar/enums/AssignmentRole.java) | Vai trò nhân sự trực tiếp tham gia vận hành trên từng chuyến đi ({@link umastar.entity.Trip}). |
| `umastar.enums` | `enum` | [`ChangeRequestStatus`](src/main/java/umastar/enums/ChangeRequestStatus.java) | - |
| `umastar.enums` | `enum` | [`CustomerType`](src/main/java/umastar/enums/CustomerType.java) | - |
| `umastar.enums` | `enum` | [`DocType`](src/main/java/umastar/enums/DocType.java) | - |
| `umastar.enums` | `enum` | [`HorseCondition`](src/main/java/umastar/enums/HorseCondition.java) | - |
| `umastar.enums` | `enum` | [`HorseConditionStage`](src/main/java/umastar/enums/HorseConditionStage.java) | Thời điểm ghi nhận nhật ký tình trạng sức khỏe ngựa trên chuyến đi. |
| `umastar.enums` | `enum` | [`HorseSex`](src/main/java/umastar/enums/HorseSex.java) | - |
| `umastar.enums` | `enum` | [`IncidentStatus`](src/main/java/umastar/enums/IncidentStatus.java) | - |
| `umastar.enums` | `enum` | [`IncidentType`](src/main/java/umastar/enums/IncidentType.java) | Loại sự cố. {@code ROUTE_DEVIATION} và {@code UNEXPECTED_STOP} do hệ thống tự phát hiện từ GPS (xe lệch tuyến, xe đứng yên lâu ngoài các điểm dừng); các loại còn lại do người thực hiện chuyến báo. |
| `umastar.enums` | `enum` | [`IssuingAgency`](src/main/java/umastar/enums/IssuingAgency.java) | - |
| `umastar.enums` | `enum` | [`NotificationType`](src/main/java/umastar/enums/NotificationType.java) | - |
| `umastar.enums` | `enum` | [`OrderStatus`](src/main/java/umastar/enums/OrderStatus.java) | - |
| `umastar.enums` | `enum` | [`ReportGroupBy`](src/main/java/umastar/enums/ReportGroupBy.java) | Cách gom nhóm của báo cáo doanh thu: theo tháng, theo khách hàng hoặc theo loại vận chuyển. |
| `umastar.enums` | `enum` | [`RequirementType`](src/main/java/umastar/enums/RequirementType.java) | - |
| `umastar.enums` | `enum` | [`ReviewDecision`](src/main/java/umastar/enums/ReviewDecision.java) | Kết quả Specialist đưa ra khi xem xét một giấy tờ đã nộp cơ quan chức năng (tương ứng APPROVED / REJECTED của {@link ApprovalStatus}). |
| `umastar.enums` | `enum` | [`Role`](src/main/java/umastar/enums/Role.java) | - |
| `umastar.enums` | `enum` | [`Severity`](src/main/java/umastar/enums/Severity.java) | - |
| `umastar.enums` | `enum` | [`StopStatus`](src/main/java/umastar/enums/StopStatus.java) | - |
| `umastar.enums` | `enum` | [`StopType`](src/main/java/umastar/enums/StopType.java) | - |
| `umastar.enums` | `enum` | [`TransportType`](src/main/java/umastar/enums/TransportType.java) | - |
| `umastar.enums` | `enum` | [`TripLogStatus`](src/main/java/umastar/enums/TripLogStatus.java) | Mốc nhật ký của chuyến. {@code DEPARTED} do bắt đầu chuyến ghi, {@code DELIVERED} do bàn giao ghi; {@code STOP_SKIPPED} và {@code STOP_REVERTED} chỉ xuất hiện khi Coordinator điều chỉnh thủ công trạng thái điểm dừng. |
| `umastar.enums` | `enum` | [`TripStatus`](src/main/java/umastar/enums/TripStatus.java) | - |
| `umastar.enums` | `enum` | [`UserStatus`](src/main/java/umastar/enums/UserStatus.java) | - |
| `umastar.enums` | `enum` | [`VehicleStatus`](src/main/java/umastar/enums/VehicleStatus.java) | - |
| `umastar.enums` | `enum` | [`VehicleType`](src/main/java/umastar/enums/VehicleType.java) | - |
| `umastar.exception` | `class` | [`AppException`](src/main/java/umastar/exception/AppException.java) | Loi nghiep vu co kiem soat. Dung: throw new AppException(ErrorCode.HORSE_NOT_FOUND); throw new AppException(ErrorCode.BUSINESS_RULE_VIOLATION, "Ngày khởi hành phải sau hôm nay ít nhất 14 ngày"); Ban thong bao rieng chi dung khi can chi tiet dong, con lai dung message mac dinh cua ErrorCode. |
| `umastar.exception` | `enum` | [`ErrorCode`](src/main/java/umastar/exception/ErrorCode.java) | Ma loi thong nhat. Moi loi gom: ma so (code), thong bao hien thi cho nguoi dung, HTTP status. QUY UOC DAI MA (moi nhom 100 so, khong de trung): 100 AUTH \| 200 TOKEN \| 300 USER \| 400 PASSWORD \| 500 FILE \| 600 SYSTEM 700 MASTER DATA (Country, City) \| 800 VEHICLE \| 900 REGULATION 1000 CUSTOMER \| 1100 HORSE \| 1200 NOTIFICATION \| 1300 ORDER \| 1400 LEGAL_DOCUMENT \| 1500 TRIP 1600 TRIP_STOP, ASSIGNMENT 1700 INCIDENT, ROUTE_CHANGE \| 1800 HANDOVER \| 1900 REPORT Them loi moi: chon so tiep theo trong dung nhom. ErrorCodeTest se bao loi neu bi trung so. |
| `umastar.exception` | `class` | [`GlobalExceptionHandler`](src/main/java/umastar/exception/GlobalExceptionHandler.java) | Bo hung loi tap trung. Moi loi -> ErrorResponse thong nhat. Quy tac: loi cua client (4xx) khong log stack trace; loi he thong (5xx) luon log day du. |
| `umastar.mapper` | `class` | [`AuthMapper`](src/main/java/umastar/mapper/AuthMapper.java) | Chuyển đổi DTO ↔ Entity cho module xác thực & tài khoản ({@code auth}). |
| `umastar.mapper` | `class` | [`CityMapper`](src/main/java/umastar/mapper/CityMapper.java) | Chuyển đổi Entity ↔ DTO cho danh mục thành phố. |
| `umastar.mapper` | `class` | [`CountryMapper`](src/main/java/umastar/mapper/CountryMapper.java) | Chuyển đổi Entity ↔ DTO cho danh mục quốc gia. |
| `umastar.mapper` | `class` | [`CustomerMapper`](src/main/java/umastar/mapper/CustomerMapper.java) | Chuyển đổi Entity ↔ DTO cho hồ sơ khách hàng. |
| `umastar.mapper` | `class` | [`HandoverMapper`](src/main/java/umastar/mapper/HandoverMapper.java) | Chuyển đổi Entity ↔ DTO cho bàn giao và chốt chi phí. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. |
| `umastar.mapper` | `class` | [`HorseConditionMapper`](src/main/java/umastar/mapper/HorseConditionMapper.java) | Chuyển đổi Entity ↔ DTO cho nhật ký sức khỏe ngựa. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. |
| `umastar.mapper` | `class` | [`HorseMapper`](src/main/java/umastar/mapper/HorseMapper.java) | Chuyển đổi Entity ↔ DTO cho ngựa đua. |
| `umastar.mapper` | `class` | [`IncidentMapper`](src/main/java/umastar/mapper/IncidentMapper.java) | Chuyển đổi Entity ↔ DTO cho sự cố. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. |
| `umastar.mapper` | `class` | [`LegalDocumentMapper`](src/main/java/umastar/mapper/LegalDocumentMapper.java) | Chuyển đổi Entity → DTO cho giấy tờ pháp lý và dựng checklist theo ngựa. |
| `umastar.mapper` | `class` | [`MyTripMapper`](src/main/java/umastar/mapper/MyTripMapper.java) | Dựng response "chuyến của tôi" cho Tài xế / Escort từ chuyến, phân công của chính họ và ngựa của đơn. |
| `umastar.mapper` | `class` | [`NotificationMapper`](src/main/java/umastar/mapper/NotificationMapper.java) | Chuyển đổi Entity → DTO cho thông báo. |
| `umastar.mapper` | `class` | [`OrderMapper`](src/main/java/umastar/mapper/OrderMapper.java) | Chuyển đổi Entity ↔ DTO cho đơn vận chuyển. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. |
| `umastar.mapper` | `class` | [`RegulationMapper`](src/main/java/umastar/mapper/RegulationMapper.java) | Chuyển đổi Entity ↔ DTO cho quy định kiểm dịch. |
| `umastar.mapper` | `class` | [`RouteChangeMapper`](src/main/java/umastar/mapper/RouteChangeMapper.java) | Chuyển đổi Entity ↔ DTO cho yêu cầu đổi lộ trình. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. |
| `umastar.mapper` | `class` | [`TrackingMapper`](src/main/java/umastar/mapper/TrackingMapper.java) | Chuyển đổi dữ liệu theo dõi lộ trình sang DTO. Các thành phần con do service nạp sẵn; mapper chỉ ghép lại. |
| `umastar.mapper` | `class` | [`TripAssignmentMapper`](src/main/java/umastar/mapper/TripAssignmentMapper.java) | Chuyển đổi Entity ↔ DTO cho phân công Tài xế / Escort. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. |
| `umastar.mapper` | `class` | [`TripMapper`](src/main/java/umastar/mapper/TripMapper.java) | Chuyển đổi Entity ↔ DTO cho chuyến vận chuyển. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. |
| `umastar.mapper` | `class` | [`TripStatusLogMapper`](src/main/java/umastar/mapper/TripStatusLogMapper.java) | Chuyển đổi Entity ↔ DTO cho nhật ký mốc lộ trình. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. |
| `umastar.mapper` | `class` | [`TripStopMapper`](src/main/java/umastar/mapper/TripStopMapper.java) | Chuyển đổi Entity ↔ DTO cho điểm dừng của chuyến. |
| `umastar.mapper` | `class` | [`UserMapper`](src/main/java/umastar/mapper/UserMapper.java) | Chuyển đổi DTO ↔ Entity cho hồ sơ cá nhân ({@code /profile}) và quản lý người dùng ({@code /users}). |
| `umastar.mapper` | `class` | [`VehicleMapper`](src/main/java/umastar/mapper/VehicleMapper.java) | Chuyển đổi Entity ↔ DTO cho phương tiện. |
| `umastar.repository` | `interface` | [`CityRepository`](src/main/java/umastar/repository/CityRepository.java) | - |
| `umastar.repository` | `interface` | [`CountryRepository`](src/main/java/umastar/repository/CountryRepository.java) | - |
| `umastar.repository` | `interface` | [`CustomerRepository`](src/main/java/umastar/repository/CustomerRepository.java) | - |
| `umastar.repository` | `interface` | [`HandoverRepository`](src/main/java/umastar/repository/HandoverRepository.java) | Biên bản bàn giao của chuyến (mỗi chuyến tối đa một biên bản). |
| `umastar.repository` | `interface` | [`HorseConditionLogRepository`](src/main/java/umastar/repository/HorseConditionLogRepository.java) | Nhật ký sức khỏe ngựa trên chuyến. |
| `umastar.repository` | `interface` | [`HorseRepository`](src/main/java/umastar/repository/HorseRepository.java) | - |
| `umastar.repository` | `interface` | [`IncidentRepository`](src/main/java/umastar/repository/IncidentRepository.java) | - |
| `umastar.repository` | `interface` | [`LegalDocumentRepository`](src/main/java/umastar/repository/LegalDocumentRepository.java) | - |
| `umastar.repository` | `interface` | [`NotificationRepository`](src/main/java/umastar/repository/NotificationRepository.java) | - |
| `umastar.repository` | `interface` | [`OrderHorseRepository`](src/main/java/umastar/repository/OrderHorseRepository.java) | Truy vấn trung gian giữa đơn vận chuyển và ngựa đua. |
| `umastar.repository` | `interface` | [`RefreshTokenRepository`](src/main/java/umastar/repository/RefreshTokenRepository.java) | - |
| `umastar.repository` | `interface` | [`RegulationRepository`](src/main/java/umastar/repository/RegulationRepository.java) | Cả hai truy vấn đều nạp sẵn quốc gia, thành phố và người cập nhật để trả response không phát sinh N+1. |
| `umastar.repository` | `interface` | [`ReportRepository`](src/main/java/umastar/repository/ReportRepository.java) | Truy vấn chỉ đọc phục vụ báo cáo quản lý (Flow 7). Chỉ trả về các dòng đã lọc theo khoảng thời gian bằng điều kiện của DB; việc cộng dồn theo nhóm và theo loại tiền do service làm bằng {@code BigDecimal}. Khoảng thời gian là nửa mở {@code [from, to)}. |
| `umastar.repository` | `interface` | [`RouteChangeRequestRepository`](src/main/java/umastar/repository/RouteChangeRequestRepository.java) | Yêu cầu đổi lộ trình khẩn cấp phát sinh từ sự cố. |
| `umastar.repository` | `interface` | [`TransportOrderRepository`](src/main/java/umastar/repository/TransportOrderRepository.java) | - |
| `umastar.repository` | `interface` | [`TripAssignmentRepository`](src/main/java/umastar/repository/TripAssignmentRepository.java) | - |
| `umastar.repository` | `interface` | [`TripLocationLogRepository`](src/main/java/umastar/repository/TripLocationLogRepository.java) | - |
| `umastar.repository` | `interface` | [`TripRepository`](src/main/java/umastar/repository/TripRepository.java) | - |
| `umastar.repository` | `interface` | [`TripStatusLogRepository`](src/main/java/umastar/repository/TripStatusLogRepository.java) | Nhật ký các mốc trạng thái của chuyến (xuất phát, đến điểm dừng, thông quan, giao hàng). |
| `umastar.repository` | `interface` | [`UserRepository`](src/main/java/umastar/repository/UserRepository.java) | - |
| `umastar.repository` | `interface` | [`VehicleRepository`](src/main/java/umastar/repository/VehicleRepository.java) | - |
| `umastar.repository.projection` | `record` | [`CompletedOrderRevenueRow`](src/main/java/umastar/repository/projection/CompletedOrderRevenueRow.java) | Một đơn COMPLETED cho báo cáo doanh thu; {@code completedAt} là lần khách xác nhận bàn giao muộn nhất của đơn. |
| `umastar.repository.projection` | `record` | [`DeliveredOrderRow`](src/main/java/umastar/repository/projection/DeliveredOrderRow.java) | Một đơn đã giao (DELIVERED / COMPLETED) cho báo cáo chi phí; {@code deliveredAt} là lần bàn giao muộn nhất của đơn. |
| `umastar.repository.projection` | `record` | [`DeliveredTripRow`](src/main/java/umastar/repository/projection/DeliveredTripRow.java) | Một chuyến đã giao cho báo cáo đúng hạn (on-time delivery). |
| `umastar.repository.projection` | `record` | [`OrderExtraCostRow`](src/main/java/umastar/repository/projection/OrderExtraCostRow.java) | Tổng chi phí phát sinh đã được duyệt (đổi lộ trình APPROVED) của một đơn. |
| `umastar.repository.projection` | `record` | [`OrderStatusCount`](src/main/java/umastar/repository/projection/OrderStatusCount.java) | Số đơn theo trạng thái (tổng quan). |
| `umastar.repository.projection` | `record` | [`TripStatusCount`](src/main/java/umastar/repository/projection/TripStatusCount.java) | Số chuyến theo trạng thái (tổng quan). |
| `umastar.security` | `record` | [`AccessTokenClaims`](src/main/java/umastar/security/AccessTokenClaims.java) | Noi dung da xac thuc cua access token. |
| `umastar.security` | `class` | [`CustomUserDetailsService`](src/main/java/umastar/security/CustomUserDetailsService.java) | Nap thong tin nguoi dung cho Spring Security va JwtAuthenticationFilter. |
| `umastar.security` | `class` | [`JwtAuthenticationFilter`](src/main/java/umastar/security/JwtAuthenticationFilter.java) | Doc Bearer access token tu header Authorization, xac thuc va gan UserPrincipal vao SecurityContext. - Khong co header Bearer: cho di tiep, Spring Security se tra 401 neu endpoint can dang nhap. - Co token nhung sai/het han/tai khoan bi khoa: tra loi JSON ngay tai day. |
| `umastar.security` | `class` | [`JwtService`](src/main/java/umastar/security/JwtService.java) | Tao va xac thuc access token (JWT, ky HS256). Token chua: sub = id nguoi dung, role, iss, iat, exp, jti. KHONG chua email hay mat khau. Refresh token KHONG phai JWT: la chuoi ngau nhien, xem SecureTokenGenerator / TokenHasher. |
| `umastar.security` | `class` | [`SecurityUtils`](src/main/java/umastar/security/SecurityUtils.java) | Helper lay thong tin nguoi dung dang dang nhap tu SecurityContext. |
| `umastar.security` | `class` | [`UserPrincipal`](src/main/java/umastar/security/UserPrincipal.java) | Nguoi dung dang dang nhap, dung trong SecurityContext. Chi giu cac truong can thiet (khong giu entity User de tranh lazy loading va lo du lieu). Quyen duoc dat dang ROLE_<TEN_ROLE> nen dung duoc @PreAuthorize("hasRole('LOGISTICS_MANAGER')"). |
| `umastar.service` | `interface` | [`AuthService`](src/main/java/umastar/service/AuthService.java) | Nghiệp vụ xác thực & tài khoản. |
| `umastar.service` | `interface` | [`CityService`](src/main/java/umastar/service/CityService.java) | Nghiệp vụ danh mục thành phố: đọc cho mọi người dùng và quản trị (CRUD) cho Logistics Manager. |
| `umastar.service` | `interface` | [`CountryService`](src/main/java/umastar/service/CountryService.java) | Nghiệp vụ danh mục quốc gia: đọc cho mọi người dùng và quản trị (CRUD) cho Logistics Manager. |
| `umastar.service` | `interface` | [`CustomerService`](src/main/java/umastar/service/CustomerService.java) | Nghiệp vụ hồ sơ khách hàng: khách tự xem/sửa hồ sơ của mình, Logistics Manager xem danh sách. |
| `umastar.service` | `interface` | [`FileStorageService`](src/main/java/umastar/service/FileStorageService.java) | - |
| `umastar.service` | `interface` | [`HandoverAutoConfirmService`](src/main/java/umastar/service/HandoverAutoConfirmService.java) | Tự xác nhận biên bản bàn giao khi khách không phản hồi (tác vụ chạy nền, Flow 7). |
| `umastar.service` | `interface` | [`HandoverService`](src/main/java/umastar/service/HandoverService.java) | Bàn giao & nghiệm thu (Flow 6): Tài xế / Escort lập biên bản, Customer xác nhận và đánh giá. |
| `umastar.service` | `interface` | [`HorseConditionService`](src/main/java/umastar/service/HorseConditionService.java) | Nhật ký sức khỏe ngựa trong suốt chuyến (Flow 4): Tài xế / Escort ghi, các bên liên quan xem. |
| `umastar.service` | `interface` | [`HorseService`](src/main/java/umastar/service/HorseService.java) | Nghiệp vụ quản lý ngựa đua. Khách hàng chỉ thấy và thao tác trên ngựa của mình; Logistics Manager và Transport Specialist được xem toàn bộ (chỉ đọc). Quyền theo role do controller kiểm tra, service lo phạm vi dữ liệu. |
| `umastar.service` | `interface` | [`IncidentService`](src/main/java/umastar/service/IncidentService.java) | Sự cố trên chuyến và xử lý khẩn cấp (Flow 5): Tài xế / Escort / Coordinator báo, Coordinator và Manager xử lý. |
| `umastar.service` | `interface` | [`LegalDocumentService`](src/main/java/umastar/service/LegalDocumentService.java) | Nghiệp vụ giấy tờ pháp lý của đơn vận chuyển (Flow 2). Quyền theo role do controller kiểm tra, service lo phạm vi dữ liệu. |
| `umastar.service` | `interface` | [`MailService`](src/main/java/umastar/service/MailService.java) | Dịch vụ gửi email thông báo/xác thực. Có thể thay thế triển khai bằng SMTP thật mà không đổi tầng nghiệp vụ. |
| `umastar.service` | `interface` | [`MaintenanceService`](src/main/java/umastar/service/MaintenanceService.java) | Dọn dẹp dữ liệu xác thực quá hạn (tác vụ chạy nền, Flow 7). |
| `umastar.service` | `interface` | [`MyTripService`](src/main/java/umastar/service/MyTripService.java) | Chuyến của tôi dành cho Tài xế / Escort: chỉ thấy các chuyến mình được phân công (kể cả chuyến chưa xác nhận, để thấy kế hoạch sắp tới; cờ {@code confirmed} cho biết kế hoạch đã chốt chưa). Chuyến không thuộc về mình được coi như không tồn tại. |
| `umastar.service` | `interface` | [`NotificationService`](src/main/java/umastar/service/NotificationService.java) | Thông báo nội bộ. Nhóm {@code notify } dành cho các service nghiệp vụ khác (đơn, chuyến, giấy tờ, sự cố...) gọi để tạo thông báo; chúng chạy chung giao dịch của nơi gọi nên nghiệp vụ bị hủy thì thông báo cũng không được lưu. Các phương thức còn lại phục vụ người dùng đọc thông báo của chính mình. |
| `umastar.service` | `interface` | [`OrderApprovalService`](src/main/java/umastar/service/OrderApprovalService.java) | Nghiệp vụ duyệt, từ chối và phân công phụ trách đơn vận chuyển (Flow 1, dành cho Logistics Manager). |
| `umastar.service` | `interface` | [`OrderFinalCostService`](src/main/java/umastar/service/OrderFinalCostService.java) | Chốt chi phí thực tế của đơn sau khi giao hàng (Flow 6). |
| `umastar.service` | `interface` | [`OrderService`](src/main/java/umastar/service/OrderService.java) | Nghiệp vụ đơn vận chuyển (Flow 1). Quyền theo role do controller kiểm tra, service lo phạm vi dữ liệu và quy tắc nghiệp vụ. |
| `umastar.service` | `interface` | [`RegulationService`](src/main/java/umastar/service/RegulationService.java) | Nghiệp vụ quản lý quy định kiểm dịch theo quốc gia / thành phố. |
| `umastar.service` | `interface` | [`ReminderService`](src/main/java/umastar/service/ReminderService.java) | Nhắc nhở định kỳ (tác vụ chạy nền, Flow 7). Mỗi phương thức trả về số thông báo đã gửi. Việc chống gửi trùng dựa trên {@link NotificationService#existsSince}: cùng một đơn, cùng loại nhắc nhở và cùng mức (7 hoặc 3 ngày) chỉ được nhắc một lần trong khoảng thời gian của mức đó. |
| `umastar.service` | `interface` | [`ReportExportService`](src/main/java/umastar/service/ReportExportService.java) | Xuất báo cáo quản lý ra tệp CSV để tải về (Flow 7). Nội dung lấy từ {@link ReportService} nên dùng chung ràng buộc khoảng ngày, cách tính và quyền truy cập với các API báo cáo dạng JSON. CSV có BOM UTF-8 và mở trực tiếp được bằng Excel; ở máy dùng dấu phân cách danh sách là dấu chấm phẩy (vd. Excel tiếng Việt) hãy dùng Data &gt; From Text/CSV để nhập. |
| `umastar.service` | `interface` | [`ReportService`](src/main/java/umastar/service/ReportService.java) | Báo cáo quản lý (Flow 7): doanh thu, chi phí, giao đúng hạn và tổng quan, chỉ đọc. |
| `umastar.service` | `interface` | [`RouteChangeService`](src/main/java/umastar/service/RouteChangeService.java) | Đổi lộ trình khẩn cấp (Flow 5): Coordinator đề xuất từ sự cố, Manager duyệt hoặc từ chối. |
| `umastar.service` | `interface` | [`TrackingService`](src/main/java/umastar/service/TrackingService.java) | Theo dõi lộ trình và bản đồ GPS (Flow 4): chỉ đọc, gom dữ liệu của chuyến / đơn cho màn hình theo dõi. |
| `umastar.service` | `interface` | [`TripAssignmentService`](src/main/java/umastar/service/TripAssignmentService.java) | Phân công Tài xế ({@code DRIVER}) và nhân viên đi kèm ({@code ESCORT}) cho chuyến (Flow 3). Chỉ Coordinator được phân công cho đơn của chuyến, và chỉ khi chuyến còn PLANNED. Mọi phương thức trả về toàn bộ danh sách phân công của chuyến sau thay đổi (tài xế trước, rồi escort, theo thời điểm phân công). <p>Thay đổi nhân sự làm chuyến mất trạng thái đã xác nhận để Coordinator xác nhận lại (việc kiểm tra đủ nhân sự tối thiểu và thông báo cho người được phân công thuộc bước xác nhận kế hoạch chuyến). |
| `umastar.service` | `interface` | [`TripExecutionService`](src/main/java/umastar/service/TripExecutionService.java) | Thực hiện chuyến trên đường (Flow 4): thao tác của Tài xế / Escort được phân công làm chuyến đổi trạng thái theo {@link umastar.statemachine.TripStateMachine}. |
| `umastar.service` | `interface` | [`TripLocationService`](src/main/java/umastar/service/TripLocationService.java) | Theo dõi vị trí GPS của chuyến đang chạy (Flow 4). Thiết bị của Tài xế / Escort gửi vị trí định kỳ; hệ thống giữ vị trí hiện tại, lưu lịch sử di chuyển có chọn lọc và tự cảnh báo khi xe lệch tuyến hoặc dừng bất thường. |
| `umastar.service` | `interface` | [`TripMonitorService`](src/main/java/umastar/service/TripMonitorService.java) | Giám sát các chuyến đang chạy (tác vụ chạy nền, Flow 7): cảnh báo mất tín hiệu GPS và trễ giờ. |
| `umastar.service` | `interface` | [`TripService`](src/main/java/umastar/service/TripService.java) | Nghiệp vụ lập kế hoạch chuyến vận chuyển (Flow 3), dành cho Fleet Coordinator được phân công đơn. |
| `umastar.service` | `interface` | [`TripStopService`](src/main/java/umastar/service/TripStopService.java) | Quản lý điểm dừng của chuyến (Flow 3). Chỉ Coordinator được phân công cho đơn của chuyến, và chỉ khi chuyến còn PLANNED. Mọi phương thức trả về toàn bộ danh sách điểm dừng sau thay đổi, theo thứ tự {@code sequenceNo} (luôn liên tục từ 1). Mỗi lần thay đổi đảm bảo: ORIGIN (nếu có) ở đầu và DESTINATION (nếu có) ở cuối, mỗi loại tối đa một điểm; giờ đến dự kiến tăng dần và nằm trong khoảng của chuyến; OTHER có tên loại; tọa độ hợp lệ. Việc chuyến đã đủ ORIGIN/DESTINATION và (đơn quốc tế) có CUSTOMS được kiểm tra khi xác nhận kế hoạch chuyến. |
| `umastar.service` | `interface` | [`TripStopStatusService`](src/main/java/umastar/service/TripStopStatusService.java) | Coordinator điều chỉnh thủ công trạng thái điểm dừng của chuyến đang chạy (sửa báo cáo sai hoặc quên của Tài xế / Escort, đánh dấu điểm bị bỏ qua). Mỗi lần điều chỉnh ghi một nhật ký {@code manual=true} kèm lý do để truy vết. |
| `umastar.service` | `interface` | [`UserService`](src/main/java/umastar/service/UserService.java) | Nghiệp vụ hồ sơ cá nhân (/profile) và quản lý người dùng (/users). |
| `umastar.service` | `interface` | [`VehicleService`](src/main/java/umastar/service/VehicleService.java) | Nghiệp vụ quản lý phương tiện vận chuyển (Fleet Coordinator). |
| `umastar.service.impl` | `class` | [`AuthServiceImpl`](src/main/java/umastar/service/impl/AuthServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`CityServiceImpl`](src/main/java/umastar/service/impl/CityServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`CloudinaryFileStorageServiceImpl`](src/main/java/umastar/service/impl/CloudinaryFileStorageServiceImpl.java) | Triển khai {@link FileStorageService} lưu ảnh & tệp lên Cloudinary (kích hoạt khi {@code app.storage.provider=cloudinary}). Dùng Cloudinary Signed Upload REST API với chữ ký SHA-1 từ {@code CLOUDINARY_CLOUD_NAME}, {@code CLOUDINARY_API_KEY}, {@code CLOUDINARY_API_SECRET}; trả về {@code secure_url} để lưu trực tiếp vào DB. |
| `umastar.service.impl` | `class` | [`CountryServiceImpl`](src/main/java/umastar/service/impl/CountryServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`CustomerServiceImpl`](src/main/java/umastar/service/impl/CustomerServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`HandoverAutoConfirmServiceImpl`](src/main/java/umastar/service/impl/HandoverAutoConfirmServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`HandoverServiceImpl`](src/main/java/umastar/service/impl/HandoverServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`HorseConditionServiceImpl`](src/main/java/umastar/service/impl/HorseConditionServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`HorseServiceImpl`](src/main/java/umastar/service/impl/HorseServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`IncidentServiceImpl`](src/main/java/umastar/service/impl/IncidentServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`LegalDocumentServiceImpl`](src/main/java/umastar/service/impl/LegalDocumentServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`LocalFileStorageServiceImpl`](src/main/java/umastar/service/impl/LocalFileStorageServiceImpl.java) | Triển khai {@link FileStorageService} lưu file lên ổ đĩa local (kích hoạt khi {@code app.storage.provider=local} hoặc chưa cấu hình): {@code {UPLOAD_DIR}/{loai}/{nam}/{thang}/{uuid}.{duoi}}. Tên file gốc KHÔNG bao giờ được dùng để đặt tên trên đĩa, nên không thể ghi đè file khác hay thoát khỏi thư mục upload. |
| `umastar.service.impl` | `class` | [`MailServiceImpl`](src/main/java/umastar/service/impl/MailServiceImpl.java) | Triển khai {@link MailService} cho môi trường phát triển (ghi log thay vì gửi SMTP thật). |
| `umastar.service.impl` | `class` | [`MaintenanceServiceImpl`](src/main/java/umastar/service/impl/MaintenanceServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`MyTripServiceImpl`](src/main/java/umastar/service/impl/MyTripServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`NotificationServiceImpl`](src/main/java/umastar/service/impl/NotificationServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`OrderApprovalServiceImpl`](src/main/java/umastar/service/impl/OrderApprovalServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`OrderFinalCostServiceImpl`](src/main/java/umastar/service/impl/OrderFinalCostServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`OrderServiceImpl`](src/main/java/umastar/service/impl/OrderServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`RegulationServiceImpl`](src/main/java/umastar/service/impl/RegulationServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`ReminderServiceImpl`](src/main/java/umastar/service/impl/ReminderServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`ReportExportServiceImpl`](src/main/java/umastar/service/impl/ReportExportServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`ReportServiceImpl`](src/main/java/umastar/service/impl/ReportServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`RouteChangeServiceImpl`](src/main/java/umastar/service/impl/RouteChangeServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`ScheduledJobs`](src/main/java/umastar/service/impl/ScheduledJobs.java) | Các tác vụ chạy nền (Flow 7). Lớp này chỉ điều phối: mỗi tác vụ gọi một service nghiệp vụ, ghi log kết quả và nuốt lỗi để một tác vụ hỏng không làm dừng lịch của các tác vụ khác. Lịch cron tính theo {@code app.jobs.zone}; có thể ghi đè bằng các thuộc tính {@code app.jobs.cleanup-cron}, {@code app.jobs.autoconfirm-cron}, {@code app.jobs.reminder-cron} và chu kỳ quét chuyến {@code app.jobs.trip-monitor-interval-ms}. Tắt tất cả bằng {@code JOBS_ENABLED=false} (nên làm khi chạy nhiều bản sao của ứng dụng vì chưa có khóa phân tán, các tác vụ sẽ chạy lặp ở mỗi bản sao). |
| `umastar.service.impl` | `class` | [`TrackingServiceImpl`](src/main/java/umastar/service/impl/TrackingServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`TripAccess`](src/main/java/umastar/service/impl/TripAccess.java) | Quy tắc quyền xem dữ liệu theo chuyến / theo đơn dùng chung cho các API chỉ đọc (nhật ký sức khỏe ngựa, theo dõi lộ trình). |
| `umastar.service.impl` | `class` | [`TripAssignmentServiceImpl`](src/main/java/umastar/service/impl/TripAssignmentServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`TripExecutionServiceImpl`](src/main/java/umastar/service/impl/TripExecutionServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`TripLocationServiceImpl`](src/main/java/umastar/service/impl/TripLocationServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`TripMonitorServiceImpl`](src/main/java/umastar/service/impl/TripMonitorServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`TripServiceImpl`](src/main/java/umastar/service/impl/TripServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`TripStopServiceImpl`](src/main/java/umastar/service/impl/TripStopServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`TripStopStatusServiceImpl`](src/main/java/umastar/service/impl/TripStopStatusServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`UserServiceImpl`](src/main/java/umastar/service/impl/UserServiceImpl.java) | `@Service` |
| `umastar.service.impl` | `class` | [`VehicleServiceImpl`](src/main/java/umastar/service/impl/VehicleServiceImpl.java) | `@Service` |
| `umastar.statemachine` | `class` | [`ApprovalStateMachine`](src/main/java/umastar/statemachine/ApprovalStateMachine.java) | Máy trạng thái tập trung cho {@link ApprovalStatus} của giấy tờ pháp lý; mọi chuyển trạng thái không hợp lệ đều trả 409 Conflict. <pre> MISSING ──► SUBMITTED ──► UNDER_REVIEW ──► APPROVED ▲ │ └── REJECTED ◄──┘ </pre> {@code REJECTED → SUBMITTED} cho phép tải giấy tờ khác lên sau khi bị từ chối (nếu không giấy tờ sẽ kẹt vĩnh viễn); {@code APPROVED} là trạng thái cuối. Không được bỏ bước: ví dụ không thể duyệt giấy tờ chưa qua nộp cơ quan chức năng. |
| `umastar.statemachine` | `class` | [`IncidentStateMachine`](src/main/java/umastar/statemachine/IncidentStateMachine.java) | Máy trạng thái tập trung cho {@link IncidentStatus}: {@code OPEN → HANDLING → RESOLVED}. Không được bỏ bước (OPEN không đóng thẳng sang RESOLVED) và RESOLVED là trạng thái cuối. Mọi chuyển trạng thái không hợp lệ đều trả 409 Conflict. |
| `umastar.statemachine` | `class` | [`OrderStateMachine`](src/main/java/umastar/statemachine/OrderStateMachine.java) | Máy trạng thái tập trung cho {@link OrderStatus}; mọi chuyển trạng thái không hợp lệ đều trả 409 Conflict. |
| `umastar.statemachine` | `class` | [`TripStateMachine`](src/main/java/umastar/statemachine/TripStateMachine.java) | Máy trạng thái tập trung cho {@link TripStatus}: {@code PLANNED → DEPARTED → IN_TRANSIT → DELIVERED}, và chỉ chuyến {@code PLANNED} mới hủy được ({@code CANCELLED}). DELIVERED và CANCELLED là trạng thái cuối. Mọi chuyển trạng thái không hợp lệ đều trả 409 Conflict. |
| `umastar.storage` | `enum` | [`AllowedFileType`](src/main/java/umastar/storage/AllowedFileType.java) | Cac dinh dang file duoc phep. Kiem tra 3 lop: duoi file, MIME khai bao, va quan trong nhat la "chu ky" (magic bytes) o dau file, vi duoi va MIME do client tu khai bao nen co the gia mao. |
| `umastar.storage` | `enum` | [`FileCategory`](src/main/java/umastar/storage/FileCategory.java) | Loai file nghiep vu: quyet dinh thu muc luu, dung luong toi da va dinh dang cho phep. Gioi han o day KHONG duoc lon hon MAX_FILE_SIZE trong .env (Spring chan truoc khi toi day). |
| `umastar.storage` | `class` | [`FileValidator`](src/main/java/umastar/storage/FileValidator.java) | Kiểm tra tệp tải lên dùng chung cho mọi backend lưu trữ (local và Cloudinary): kiểm tra rỗng, giới hạn dung lượng theo {@link FileCategory}, tên file, đuôi, MIME và magic bytes. |
| `umastar.storage` | `record` | [`StoredFile`](src/main/java/umastar/storage/StoredFile.java) | Kết quả lưu file. @param path đường dẫn lưu trong DB ({@code file_url} / {@code photo_url}): URL Cloudinary {@code https://...} hoặc đường dẫn tương đối local @param originalName tên file gốc người dùng tải lên (chỉ để hiển thị) @param contentType MIME đã được xác thực theo nội dung file @param size dung lượng (byte) |
| `umastar.storage` | `class` | [`StoredImageUrlPolicy`](src/main/java/umastar/storage/StoredImageUrlPolicy.java) | Kiểm tra đường dẫn / URL ảnh có thực sự do API upload của hệ thống sinh ra theo cấu hình {@code STORAGE_PROVIDER} hiện hành hay không: {@link #isValid(String)} cho ảnh thường ({@code FileCategory.IMAGE}) và {@link #isValidSignature(String)} cho chữ ký ({@code FileCategory.SIGNATURE}). Chặn URL ngoài, path traversal hoặc file thuộc nhóm khác. |
| `umastar.storage` | `record` | [`ValidatedFile`](src/main/java/umastar/storage/ValidatedFile.java) | Kết quả kiểm tra hợp lệ của tệp tải lên trước khi lưu trữ. |
| `umastar.util` | `class` | [`CsvWriter`](src/main/java/umastar/util/CsvWriter.java) | Ghi CSV theo RFC 4180 để người dùng tải về và mở bằng Excel: dấu phẩy ngăn cột, mỗi dòng kết thúc bằng CRLF, có BOM UTF-8 ở đầu để Excel hiển thị đúng tiếng Việt. Ô văn bản bắt đầu bằng {@code = + - @} hoặc ký tự điều khiển được thêm dấu {@code '} phía trước để không bị Excel hiểu là công thức (CSV injection, vì tên khách hàng, mã đơn... do người dùng nhập); số ({@link Number}) không bị đổi. |
| `umastar.util` | `class` | [`EnumSets`](src/main/java/umastar/util/EnumSets.java) | Tiện ích chuẩn hóa tập giá trị enum: bỏ phần tử null và luôn trả về {@link EnumSet} (thứ tự duyệt cố định theo khai báo enum). |
| `umastar.util` | `class` | [`GeoUtils`](src/main/java/umastar/util/GeoUtils.java) | Tính toán hình học trên bề mặt Trái Đất cho theo dõi GPS: khoảng cách giữa hai điểm và khoảng cách từ một điểm tới tuyến đường (đường gấp khúc nối các điểm dừng). Toàn bộ khoảng cách tính bằng mét; tuyến được xấp xỉ bằng các đoạn thẳng trong mặt phẳng cục bộ quanh điểm cần đo, đủ chính xác cho ngưỡng cảnh báo hàng chục km. |
| `umastar.util` | `class` | [`InputNormalizer`](src/main/java/umastar/util/InputNormalizer.java) | Chuẩn hóa chuỗi đầu vào dùng chung cho các DTO request. |
| `umastar.util` | `class` | [`OrderCodeGenerator`](src/main/java/umastar/util/OrderCodeGenerator.java) | Sinh mã đơn vận chuyển ngắn gọn, dễ đọc theo ngày UTC (VD: {@code ORD-20261205-A9K3M2}). |
| `umastar.util` | `class` | [`PageableFactory`](src/main/java/umastar/util/PageableFactory.java) | - |
| `umastar.util` | `class` | [`PasswordPolicy`](src/main/java/umastar/util/PasswordPolicy.java) | Chinh sach mat khau dung chung (seed Manager, dang ky, doi mat khau, dat lai mat khau): 8 ky tu tro len, co chu hoa, chu thuong, chu so, va toi da 72 byte (gioi han cua BCrypt). |
| `umastar.util` | `class` | [`SecureTokenGenerator`](src/main/java/umastar/util/SecureTokenGenerator.java) | - |
| `umastar.util` | `class` | [`SqlLike`](src/main/java/umastar/util/SqlLike.java) | Dựng mẫu tìm kiếm {@code LIKE '%từ khóa%'} an toàn: thoát các ký tự đặc biệt {@code % _ \} để người dùng không "chèn" wildcard. |
| `umastar.util` | `class` | [`TokenHasher`](src/main/java/umastar/util/TokenHasher.java) | - |
| `umastar.validation` | `class` | [`StrongPassword`](src/main/java/umastar/validation/StrongPassword.java) | `@Documented`, `@Constraint`, `@Target`, `@Retention` |
| `umastar.validation` | `class` | [`StrongPasswordValidator`](src/main/java/umastar/validation/StrongPasswordValidator.java) | Bộ kiểm tra của {@link StrongPassword}: ủy quyền hoàn toàn cho {@link PasswordPolicy} để chỉ có một nguồn quy tắc. |
| `umastar.validation` | `class` | [`ValidHorseBirthDate`](src/main/java/umastar/validation/ValidHorseBirthDate.java) | `@Documented`, `@Constraint`, `@Target`, `@Retention` |
| `umastar.validation` | `class` | [`ValidHorseBirthDateValidator`](src/main/java/umastar/validation/ValidHorseBirthDateValidator.java) | Bộ kiểm tra ngày sinh ngựa cho {@link ValidHorseBirthDate}; tính theo ngày UTC như mọi thời điểm khác của hệ thống. |
| `umastar.validation` | `class` | [`ValidPhone`](src/main/java/umastar/validation/ValidPhone.java) | `@Documented`, `@Constraint`, `@Target`, `@Retention` |
| `umastar.validation` | `class` | [`ValidPhoneValidator`](src/main/java/umastar/validation/ValidPhoneValidator.java) | Bộ kiểm tra số điện thoại Việt Nam cho {@link ValidPhone}. |

### API Endpoints (Controllers)

| Controller | Method | Path | Handler | Mô tả |
|---|---|---|---|---|
| `AdminCityController` | `GET` | `/api/v1/admin/cities` | `searchCities()` | [LOGISTICS_MANAGER] Danh sách thành phố (quản trị) |
| `AdminCityController` | `GET` | `/api/v1/admin/cities/{id}` | `getCity()` | [LOGISTICS_MANAGER] Chi tiết thành phố (quản trị) |
| `AdminCityController` | `POST` | `/api/v1/admin/cities` | `createCity()` | [LOGISTICS_MANAGER] Tạo thành phố |
| `AdminCityController` | `PUT` | `/api/v1/admin/cities/{id}` | `updateCity()` | [LOGISTICS_MANAGER] Cập nhật thành phố |
| `AdminCityController` | `DELETE` | `/api/v1/admin/cities/{id}` | `deactivateCity()` | [LOGISTICS_MANAGER] Vô hiệu hóa thành phố (xóa mềm) |
| `AdminCountryController` | `GET` | `/api/v1/admin/countries` | `searchCountries()` | [LOGISTICS_MANAGER] Danh sách quốc gia (quản trị) |
| `AdminCountryController` | `GET` | `/api/v1/admin/countries/{id}` | `getCountry()` | [LOGISTICS_MANAGER] Chi tiết quốc gia (quản trị) |
| `AdminCountryController` | `POST` | `/api/v1/admin/countries` | `createCountry()` | [LOGISTICS_MANAGER] Tạo quốc gia |
| `AdminCountryController` | `PUT` | `/api/v1/admin/countries/{id}` | `updateCountry()` | [LOGISTICS_MANAGER] Cập nhật quốc gia |
| `AdminCountryController` | `DELETE` | `/api/v1/admin/countries/{id}` | `deactivateCountry()` | [LOGISTICS_MANAGER] Vô hiệu hóa quốc gia (xóa mềm) |
| `AuthController` | `POST` | `/api/v1/auth/register` | `register()` | [Công khai] Đăng ký tài khoản khách hàng |
| `AuthController` | `POST` | `/api/v1/auth/login` | `login()` | [Công khai] Đăng nhập |
| `AuthController` | `POST` | `/api/v1/auth/refresh` | `refresh()` | [Công khai] Làm mới access token (xoay vòng refresh token) |
| `AuthController` | `POST` | `/api/v1/auth/logout` | `logout()` | [Công khai] Đăng xuất khỏi thiết bị hiện tại |
| `AuthController` | `POST` | `/api/v1/auth/logout-all` | `logoutAll()` | [Mọi role đã đăng nhập] Đăng xuất khỏi tất cả thiết bị |
| `AuthController` | `POST` | `/api/v1/auth/change-password` | `changePassword()` | [Mọi role đã đăng nhập] Đổi mật khẩu |
| `AuthController` | `POST` | `/api/v1/auth/forgot-password` | `forgotPassword()` | [Công khai] Quên mật khẩu |
| `AuthController` | `POST` | `/api/v1/auth/reset-password` | `resetPassword()` | [Công khai] Đặt lại mật khẩu |
| `CountryController` | `GET` | `/api/v1/countries` | `listCountries()` | [Mọi role đã đăng nhập] Danh sách quốc gia theo loại đơn |
| `CountryController` | `GET` | `/api/v1/countries/{id}/cities` | `listCities()` | [Mọi role đã đăng nhập] Danh sách thành phố của một quốc gia |
| `CustomerController` | `GET` | `/api/v1/customers/profile` | `getMyProfile()` | [CUSTOMER] Xem hồ sơ khách hàng của tôi |
| `CustomerController` | `PUT` | `/api/v1/customers/profile` | `updateMyProfile()` | [CUSTOMER] Cập nhật hồ sơ khách hàng của tôi |
| `CustomerController` | `GET` | `/api/v1/customers` | `searchCustomers()` | [LOGISTICS_MANAGER] Danh sách khách hàng |
| `CustomerController` | `GET` | `/api/v1/customers/{id}` | `getCustomer()` | [LOGISTICS_MANAGER] Chi tiết khách hàng |
| `FileController` | `POST` | `/api/v1/files/upload` | `uploadFile()` | [Mọi role đã đăng nhập] Tải ảnh hoặc tài liệu lên |
| `FileController` | `GET` | `/api/v1/files/{directory}/{year}/{month}/{filename}` | `loadLocalFile()` | [Mọi role đã đăng nhập] Xem / tải tệp đã lưu cục bộ |
| `HandoverController` | `POST` | `/api/v1/trips/{id}/handover` | `createHandover()` | [DRIVER, ESCORT] Lập biên bản bàn giao |
| `HandoverController` | `GET` | `/api/v1/trips/{id}/handover` | `getHandoverByTrip()` | [Mọi vai trò liên quan] Xem biên bản bàn giao của chuyến |
| `HandoverController` | `POST` | `/api/v1/handovers/{id}/confirm` | `confirmHandover()` | [CUSTOMER] Xác nhận bàn giao & đánh giá |
| `HorseConditionController` | `POST` | `/api/v1/trips/{id}/horse-conditions` | `recordCondition()` | [DRIVER, ESCORT] Ghi nhật ký sức khỏe ngựa |
| `HorseConditionController` | `GET` | `/api/v1/trips/{id}/horse-conditions` | `listConditions()` | [Mọi vai trò liên quan] Xem nhật ký sức khỏe ngựa của chuyến |
| `HorseController` | `GET` | `/api/v1/horses` | `searchHorses()` | [CUSTOMER, LOGISTICS_MANAGER, TRANSPORT_SPECIALIST] Danh sách ngựa |
| `HorseController` | `GET` | `/api/v1/horses/{id}` | `getHorse()` | [CUSTOMER, LOGISTICS_MANAGER, TRANSPORT_SPECIALIST] Chi tiết ngựa |
| `HorseController` | `POST` | `/api/v1/horses` | `createHorse()` | [CUSTOMER] Đăng ký ngựa |
| `HorseController` | `PUT` | `/api/v1/horses/{id}` | `updateHorse()` | [CUSTOMER] Cập nhật ngựa |
| `HorseController` | `DELETE` | `/api/v1/horses/{id}` | `deleteHorse()` | [CUSTOMER] Xóa ngựa |
| `IncidentController` | `POST` | `/api/v1/trips/{id}/incidents` | `reportIncident()` | [DRIVER, ESCORT, FLEET_COORDINATOR] Báo cáo sự cố |
| `IncidentController` | `GET` | `/api/v1/incidents` | `listIncidents()` | [FLEET_COORDINATOR, LOGISTICS_MANAGER, DRIVER, ESCORT] Danh sách sự cố |
| `IncidentController` | `GET` | `/api/v1/incidents/{id}` | `getIncident()` | [FLEET_COORDINATOR, LOGISTICS_MANAGER, DRIVER, ESCORT] Chi tiết sự cố |
| `IncidentController` | `PATCH` | `/api/v1/incidents/{id}/status` | `updateStatus()` | [FLEET_COORDINATOR, LOGISTICS_MANAGER] Xử lý sự cố (đổi trạng thái) |
| `LegalDocumentController` | `GET` | `/api/v1/orders/{id}/documents` | `getOrderDocuments()` | [CUSTOMER, TRANSPORT_SPECIALIST, LOGISTICS_MANAGER] Checklist giấy tờ của đơn |
| `LegalDocumentController` | `POST` | `/api/v1/documents/{id}/upload` | `uploadDocument()` | [CUSTOMER, TRANSPORT_SPECIALIST] Tải giấy tờ lên |
| `LegalDocumentController` | `PATCH` | `/api/v1/documents/{id}/submit` | `submitToAgency()` | [TRANSPORT_SPECIALIST] Nộp giấy tờ lên cơ quan chức năng |
| `LegalDocumentController` | `PATCH` | `/api/v1/documents/{id}/review` | `reviewDocument()` | [TRANSPORT_SPECIALIST] Cập nhật kết quả duyệt giấy tờ |
| `LegalDocumentController` | `POST` | `/api/v1/orders/{id}/documents/remind` | `remindMissingDocuments()` | [TRANSPORT_SPECIALIST] Nhắc khách bổ sung giấy tờ |
| `MyTripController` | `GET` | `/api/v1/my/trips` | `getMyTrips()` | [DRIVER, ESCORT] Danh sách chuyến được phân công |
| `MyTripController` | `GET` | `/api/v1/my/trips/{id}` | `getMyTrip()` | [DRIVER, ESCORT] Chi tiết chuyến được phân công |
| `NotificationController` | `GET` | `/api/v1/notifications` | `getMyNotifications()` | Danh sách thông báo của tôi |
| `NotificationController` | `GET` | `/api/v1/notifications/unread-count` | `getUnreadCount()` | Đếm thông báo chưa đọc |
| `NotificationController` | `PATCH` | `/api/v1/notifications/{id}/read` | `markAsRead()` | Đánh dấu một thông báo đã đọc |
| `NotificationController` | `PATCH` | `/api/v1/notifications/read-all` | `markAllAsRead()` | Đánh dấu tất cả đã đọc |
| `OrderController` | `POST` | `/api/v1/orders` | `createOrder()` | [CUSTOMER] Tạo đơn vận chuyển |
| `OrderController` | `GET` | `/api/v1/orders` | `searchOrders()` | [CUSTOMER, LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR] Danh sách đơn vận chuyển |
| `OrderController` | `GET` | `/api/v1/orders/{id}` | `getOrder()` | [CUSTOMER, LOGISTICS_MANAGER, TRANSPORT_SPECIALIST, FLEET_COORDINATOR] Chi tiết đơn vận chuyển |
| `OrderController` | `PUT` | `/api/v1/orders/{id}` | `updateOrder()` | [CUSTOMER] Sửa đơn vận chuyển |
| `OrderController` | `POST` | `/api/v1/orders/{id}/cancel` | `cancelOrder()` | [CUSTOMER, LOGISTICS_MANAGER] Hủy đơn vận chuyển |
| `OrderController` | `POST` | `/api/v1/orders/{id}/approve` | `approveOrder()` | [LOGISTICS_MANAGER] Duyệt đơn vận chuyển & phân công phụ trách |
| `OrderController` | `POST` | `/api/v1/orders/{id}/reject` | `rejectOrder()` | [LOGISTICS_MANAGER] Từ chối đơn vận chuyển |
| `OrderController` | `PATCH` | `/api/v1/orders/{id}/assign` | `assignOrder()` | [LOGISTICS_MANAGER] Phân công lại người phụ trách đơn |
| `OrderFinalCostController` | `PATCH` | `/api/v1/orders/{id}/final-cost` | `updateFinalCost()` | [LOGISTICS_MANAGER] Chốt chi phí thực tế của đơn |
| `ProfileController` | `GET` | `/api/v1/profile` | `getProfile()` | [Mọi role đã đăng nhập] Xem hồ sơ cá nhân |
| `ProfileController` | `PUT` | `/api/v1/profile` | `updateProfile()` | [Mọi role đã đăng nhập] Cập nhật hồ sơ cá nhân |
| `RegulationController` | `GET` | `/api/v1/regulations` | `searchRegulations()` | [TRANSPORT_SPECIALIST, LOGISTICS_MANAGER, CUSTOMER] Danh sách quy định kiểm dịch |
| `RegulationController` | `GET` | `/api/v1/regulations/{id}` | `getRegulation()` | [TRANSPORT_SPECIALIST, LOGISTICS_MANAGER, CUSTOMER] Chi tiết quy định kiểm dịch |
| `RegulationController` | `POST` | `/api/v1/regulations` | `createRegulation()` | [TRANSPORT_SPECIALIST] Tạo quy định kiểm dịch |
| `RegulationController` | `PUT` | `/api/v1/regulations/{id}` | `updateRegulation()` | [TRANSPORT_SPECIALIST] Cập nhật quy định kiểm dịch |
| `RegulationController` | `DELETE` | `/api/v1/regulations/{id}` | `deactivateRegulation()` | [TRANSPORT_SPECIALIST] Vô hiệu hóa quy định kiểm dịch (xóa mềm) |
| `ReportController` | `GET` | `/api/v1/reports/revenue` | `getRevenue()` | [LOGISTICS_MANAGER] Báo cáo doanh thu |
| `ReportController` | `GET` | `/api/v1/reports/costs` | `getCosts()` | [LOGISTICS_MANAGER] Báo cáo chi phí |
| `ReportController` | `GET` | `/api/v1/reports/on-time-delivery` | `getOnTimeDelivery()` | [LOGISTICS_MANAGER] Báo cáo giao đúng hạn (on-time delivery) |
| `ReportController` | `GET` | `/api/v1/reports/summary` | `getSummary()` | [LOGISTICS_MANAGER] Tổng quan (dashboard) |
| `ReportController` | `GET` | `/api/v1/reports/revenue/export` | `exportRevenue()` | [LOGISTICS_MANAGER] Tải báo cáo doanh thu (CSV) |
| `ReportController` | `GET` | `/api/v1/reports/costs/export` | `exportCosts()` | [LOGISTICS_MANAGER] Tải báo cáo chi phí (CSV) |
| `ReportController` | `GET` | `/api/v1/reports/on-time-delivery/export` | `exportOnTimeDelivery()` | [LOGISTICS_MANAGER] Tải báo cáo giao đúng hạn (CSV) |
| `ReportController` | `GET` | `/api/v1/reports/summary/export` | `exportSummary()` | [LOGISTICS_MANAGER] Tải tổng quan (CSV) |
| `RouteChangeController` | `POST` | `/api/v1/incidents/{id}/route-change` | `proposeRouteChange()` | [FLEET_COORDINATOR] Đề xuất đổi lộ trình từ sự cố |
| `RouteChangeController` | `POST` | `/api/v1/route-changes/{id}/approve` | `approve()` | [LOGISTICS_MANAGER] Duyệt đổi lộ trình |
| `RouteChangeController` | `POST` | `/api/v1/route-changes/{id}/reject` | `reject()` | [LOGISTICS_MANAGER] Từ chối đổi lộ trình |
| `RouteChangeController` | `GET` | `/api/v1/route-changes` | `listRouteChanges()` | [LOGISTICS_MANAGER, FLEET_COORDINATOR] Danh sách yêu cầu đổi lộ trình |
| `TrackingController` | `GET` | `/api/v1/orders/{id}/tracking` | `getOrderTracking()` | [Mọi vai trò liên quan] Theo dõi lộ trình theo đơn |
| `TrackingController` | `GET` | `/api/v1/trips/{id}/tracking` | `getTripTracking()` | [Mọi vai trò liên quan] Theo dõi lộ trình theo chuyến |
| `TripController` | `POST` | `/api/v1/orders/{orderId}/trips` | `createTrip()` | [FLEET_COORDINATOR] Tạo chuyến cho đơn |
| `TripController` | `PUT` | `/api/v1/trips/{id}` | `updateTrip()` | [FLEET_COORDINATOR] Sửa chuyến |
| `TripController` | `POST` | `/api/v1/trips/{id}/confirm` | `confirmTrip()` | [FLEET_COORDINATOR] Xác nhận kế hoạch chuyến |
| `TripController` | `POST` | `/api/v1/trips/{id}/cancel` | `cancelTrip()` | [FLEET_COORDINATOR] Hủy chuyến |
| `TripController` | `POST` | `/api/v1/trips/{id}/stops` | `addStop()` | [FLEET_COORDINATOR] Thêm điểm dừng |
| `TripController` | `PUT` | `/api/v1/trips/{id}/stops/{stopId}` | `updateStop()` | [FLEET_COORDINATOR] Sửa điểm dừng |
| `TripController` | `DELETE` | `/api/v1/trips/{id}/stops/{stopId}` | `deleteStop()` | [FLEET_COORDINATOR] Xóa điểm dừng |
| `TripController` | `PATCH` | `/api/v1/trips/{id}/stops/reorder` | `reorderStops()` | [FLEET_COORDINATOR] Sắp xếp lại điểm dừng |
| `TripController` | `POST` | `/api/v1/trips/{id}/assignments` | `addAssignment()` | [FLEET_COORDINATOR] Phân công Tài xế / Escort |
| `TripController` | `DELETE` | `/api/v1/trips/{id}/assignments/{assignmentId}` | `deleteAssignment()` | [FLEET_COORDINATOR] Gỡ phân công Tài xế / Escort |
| `TripExecutionController` | `POST` | `/api/v1/trips/{id}/start` | `startTrip()` | [DRIVER, ESCORT] Bắt đầu chuyến |
| `TripExecutionController` | `POST` | `/api/v1/trips/{id}/status-logs` | `reportStatusLog()` | [DRIVER, ESCORT, FLEET_COORDINATOR] Báo cáo mốc lộ trình |
| `TripExecutionController` | `POST` | `/api/v1/trips/{id}/location` | `updateLocation()` | [DRIVER, ESCORT] Cập nhật vị trí GPS |
| `TripExecutionController` | `PATCH` | `/api/v1/trips/{id}/stops/{stopId}/status` | `adjustStopStatus()` | [FLEET_COORDINATOR] Điều chỉnh trạng thái điểm dừng thủ công |
| `UserController` | `POST` | `/api/v1/users` | `createUser()` | [LOGISTICS_MANAGER] Tạo tài khoản nhân viên |
| `UserController` | `GET` | `/api/v1/users` | `listUsers()` | [LOGISTICS_MANAGER] Danh sách người dùng |
| `UserController` | `GET` | `/api/v1/users/{id}` | `getUser()` | [LOGISTICS_MANAGER] Chi tiết người dùng |
| `UserController` | `PATCH` | `/api/v1/users/{id}/status` | `updateUserStatus()` | [LOGISTICS_MANAGER] Cập nhật trạng thái tài khoản |
| `VehicleController` | `GET` | `/api/v1/vehicles` | `searchVehicles()` | [FLEET_COORDINATOR, LOGISTICS_MANAGER] Danh sách phương tiện |
| `VehicleController` | `GET` | `/api/v1/vehicles/{id}` | `getVehicle()` | [FLEET_COORDINATOR, LOGISTICS_MANAGER] Chi tiết phương tiện |
| `VehicleController` | `POST` | `/api/v1/vehicles` | `createVehicle()` | [FLEET_COORDINATOR] Tạo phương tiện |
| `VehicleController` | `PUT` | `/api/v1/vehicles/{id}` | `updateVehicle()` | [FLEET_COORDINATOR] Cập nhật phương tiện |
| `VehicleController` | `DELETE` | `/api/v1/vehicles/{id}` | `deleteVehicle()` | [FLEET_COORDINATOR] Xóa phương tiện |

### Business Services

- **`CustomUserDetailsService`** (`src/main/java/umastar/security/CustomUserDetailsService.java`): Nap thong tin nguoi dung cho Spring Security va JwtAuthenticationFilter.
  - `loadUserByUsername(String email)` -> `UserDetails`
  - `findById(UUID id)` -> `Optional<UserPrincipal>`
- **`AuthServiceImpl`** (`src/main/java/umastar/service/impl/AuthServiceImpl.java`)
  - `register(RegisterRequest request)` -> `RegisterResponse`: Quy trình: kiểm tra email chưa dùng -> mã hóa mật khẩu (BCrypt) -> lưu User(CUSTOMER) -> lưu Customer liên kết 1-1. Hai lần đăng ký trùng email cùng lúc: bước kiểm tra không chặn được, nhưng ràng buộc {@code uk_users_email} của DB sẽ chặn và {@code GlobalExceptionHandler} đổi thành EMAIL_ALREADY_EXISTS.
  - `login(LoginRequest request, String userAgent, String ipAddress)` -> `AuthResponse`: Quy trình đăng nhập: 1. Tìm user theo email (không tìm thấy vẫn chạy BCrypt giả rồi báo INVALID_CREDENTIALS). 2. Chặn tài khoản đang bị khóa (UserStatus.LOCKED hoặc lockedUntil còn hiệu lực). 3. Nếu đã hết thời gian khóa tạm, reset bộ đếm lỗi; kiểm tra mật khẩu. 4. Sai mật khẩu -> tăng failedLoginAttempts, đạt 5 lần thì khóa 15 phút (noRollbackFor giữ được bộ đếm). 5. Đúng mật khẩu -> chặn nếu INACTIVE, ngược lại reset bộ đếm, ghi lastLoginAt, cấp access + refresh token.
  - `refresh(RefreshTokenRequest request, String userAgent, String ipAddress)` -> `AuthResponse`: Quy trình làm mới (rotation): 1. Băm token nhận được (SHA-256) rồi tìm và khóa dòng token; không có -> INVALID_REFRESH_TOKEN. 2. Token đã bị thu hồi mà vẫn được dùng -> nghi bị đánh cắp: thu hồi CẢ HỌ token, báo REFRESH_TOKEN_REVOKED. 3. Token hết hạn -> INVALID_REFRESH_TOKEN. 4. Tài khoản bị vô hiệu hóa/khóa -> ACCOUNT_DISABLED/ACCOUNT_LOCKED (không xoay vòng). 5. Hợp lệ -> lưu token mới (cùng familyId), thu hồi token cũ và ghi replacedByTokenId, trả cặp token mới.
  - `logout(RefreshTokenRequest request)` -> `void`: Đăng xuất một thiết bị (idempotent): thu hồi cả họ token của refresh token gửi lên.
  - `logoutAll(UUID userId)` -> `void`: Đăng xuất mọi thiết bị: thu hồi tất cả refresh token còn hiệu lực của người dùng.
  - `changePassword(UUID userId, ChangePasswordRequest request)` -> `void`: Đổi mật khẩu của người đang đăng nhập.
  - `forgotPassword(ForgotPasswordRequest request)` -> `MessageResponse`: Yêu cầu đặt lại mật khẩu: rate limit đồng nhất cho cả email có thật và không có thật để không lộ tài khoản, sinh token ngẫu nhiên lưu hash SHA-256 + hạn dùng + thời điểm yêu cầu trên {@code users}.
  - `resetPassword(ResetPasswordRequest request)` -> `void`: Đặt lại mật khẩu bằng mã reset từ email. {@code noRollbackFor = AppException}: xóa token đã hết hạn vẫn được lưu lại để tránh kiểm tra lặp.
- **`CityServiceImpl`** (`src/main/java/umastar/service/impl/CityServiceImpl.java`)
  - `listCities(UUID countryId)` -> `List<CityResponse>`
  - `getCity(UUID cityId)` -> `CityDetailResponse`
  - `createCity(CreateCityRequest request)` -> `CityDetailResponse`: Quốc gia phải tồn tại (có thể đang bị vô hiệu hóa để chuẩn bị dữ liệu trước), múi giờ phải hợp lệ, tên không trùng trong cùng quốc gia (không phân biệt hoa thường, tính cả thành phố đã vô hiệu hóa). Trùng tên song song được ràng buộc {@code uk_city_country_name} của DB chặn lại.
  - `updateCity(UUID cityId, UpdateCityRequest request)` -> `CityDetailResponse`
  - `deactivateCity(UUID cityId)` -> `void`
- **`CloudinaryFileStorageServiceImpl`** (`src/main/java/umastar/service/impl/CloudinaryFileStorageServiceImpl.java`): Triển khai {@link FileStorageService} lưu ảnh & tệp lên Cloudinary (kích hoạt khi {@code app.storage.provider=cloudinary}). Dùng Cloudinary Signed Upload REST API với chữ ký SHA-1 từ {@code CLOUDINARY_CLOUD_NAME}, {@code CLOUDINARY_API_KEY}, {@code CLOUDINARY_API_SECRET}; trả về {@code secure_url} để lưu trực tiếp vào DB.
  - `store(MultipartFile file, FileCategory category)` -> `StoredFile`
  - `load(String path)` -> `Resource`
  - `delete(String path)` -> `void`
- **`CountryServiceImpl`** (`src/main/java/umastar/service/impl/CountryServiceImpl.java`)
  - `listCountries(TransportType scope)` -> `List<CountryResponse>`
  - `getCountry(UUID countryId)` -> `CountryDetailResponse`
  - `createCountry(CreateCountryRequest request)` -> `CountryDetailResponse`: Mã quốc gia phải chưa dùng; chỉ được có MỘT nước sở tại trong toàn hệ thống (tính cả nước đã vô hiệu hóa). Hai yêu cầu tạo cùng mã chạy song song: ràng buộc {@code uk_countries_iso_code} của DB sẽ chặn và {@code GlobalExceptionHandler} đổi thành COUNTRY_CODE_ALREADY_EXISTS.
  - `updateCountry(UUID countryId, UpdateCountryRequest request)` -> `CountryDetailResponse`
  - `deactivateCountry(UUID countryId)` -> `void`
- **`CustomerServiceImpl`** (`src/main/java/umastar/service/impl/CustomerServiceImpl.java`)
  - `getMyProfile(UUID userId)` -> `CustomerResponse`
  - `updateMyProfile(UUID userId, UpdateCustomerProfileRequest request)` -> `CustomerResponse`: Mọi kiểm tra (hồ sơ, quốc gia) chạy TRƯỚC khi gán dữ liệu, nên khi báo lỗi thì hồ sơ không bị đổi dở.
  - `getCustomer(UUID customerId)` -> `CustomerResponse`
- **`HandoverAutoConfirmServiceImpl`** (`src/main/java/umastar/service/impl/HandoverAutoConfirmServiceImpl.java`)
  - `autoConfirmOverdue()` -> `int`
- **`HandoverServiceImpl`** (`src/main/java/umastar/service/impl/HandoverServiceImpl.java`)
  - `createHandover(UUID userId, UUID tripId, CreateHandoverRequest request)` -> `HandoverResponse`: Thứ tự kiểm tra: chuyến → người lập được phân công → chưa có biên bản → chuyến đang trên đường → đã đến điểm đích → chữ ký/ảnh hợp lệ; chỉ ghi sau khi mọi kiểm tra qua.
  - `getHandoverByTrip(UUID userId, Role role, UUID tripId)` -> `HandoverResponse`
  - `confirmHandover(UUID userId, UUID handoverId, ConfirmHandoverRequest request)` -> `HandoverResponse`: Thứ tự kiểm tra: khóa biên bản → đúng khách chủ đơn → chưa xác nhận; ghi xác nhận rồi mới xét hoàn tất đơn.
- **`HorseConditionServiceImpl`** (`src/main/java/umastar/service/impl/HorseConditionServiceImpl.java`)
  - `recordCondition(UUID userId, UUID tripId, CreateHorseConditionRequest request)` -> `HorseConditionResponse`: Thứ tự kiểm tra: chuyến → người ghi được phân công → giai đoạn khớp trạng thái chuyến → ngựa thuộc đơn → ghi chú/ảnh; chỉ ghi khi mọi kiểm tra qua.
- **`HorseServiceImpl`** (`src/main/java/umastar/service/impl/HorseServiceImpl.java`)
  - `getHorse(UUID userId, Role role, UUID horseId)` -> `HorseResponse`
  - `createHorse(UUID userId, CreateHorseRequest request)` -> `HorseResponse`: Hai yêu cầu đăng ký cùng số microchip chạy song song: ràng buộc {@code uk_horses_microchip_no} của DB sẽ chặn và {@code GlobalExceptionHandler} đổi thành MICROCHIP_ALREADY_EXISTS.
  - `updateHorse(UUID userId, UUID horseId, UpdateHorseRequest request)` -> `HorseResponse`: Mọi kiểm tra chạy TRƯỚC khi gán dữ liệu, nên khi báo lỗi thì ngựa không bị đổi dở.
  - `deleteHorse(UUID userId, UUID horseId)` -> `void`
- **`IncidentServiceImpl`** (`src/main/java/umastar/service/impl/IncidentServiceImpl.java`)
  - `reportIncident(UUID userId, Role role, UUID tripId, CreateIncidentRequest request)` -> `IncidentResponse`: Thứ tự kiểm tra: chuyến → người báo → chuyến đang chạy → loại sự cố → ngựa → tọa độ → ảnh; chỉ ghi khi mọi kiểm tra qua.
  - `getIncident(UUID userId, Role role, UUID incidentId)` -> `IncidentResponse`
  - `updateStatus(UUID userId, Role role, UUID incidentId, UpdateIncidentStatusRequest request)` -> `IncidentResponse`: Thứ tự kiểm tra: sự cố → quyền (Manager hoặc Coordinator phụ trách) → đồ thị trạng thái → ghi chú xử lý; chỉ ghi khi mọi kiểm tra qua.
- **`LegalDocumentServiceImpl`** (`src/main/java/umastar/service/impl/LegalDocumentServiceImpl.java`)
  - `getOrderDocuments(UUID userId, Role role, UUID orderId)` -> `OrderDocumentChecklistResponse`
  - `submitToAgency(UUID documentId, SubmitDocumentRequest request)` -> `LegalDocumentResponse`
  - `reviewDocument(UUID specialistId, UUID documentId, ReviewDocumentRequest request)` -> `DocumentReviewResponse`: Khóa đơn trước khi kiểm tra "đã đủ giấy tờ chưa" để duyệt đồng thời không bỏ sót việc đẩy đơn sang READY. Mọi kiểm tra (đơn, đồ thị trạng thái, lý do từ chối) chạy TRƯỚC khi ghi dữ liệu.
  - `remindMissingDocuments(UUID orderId)` -> `DocumentReminderResponse`
  - `afterCommit()` -> `void`
- **`LocalFileStorageServiceImpl`** (`src/main/java/umastar/service/impl/LocalFileStorageServiceImpl.java`): Triển khai {@link FileStorageService} lưu file lên ổ đĩa local (kích hoạt khi {@code app.storage.provider=local} hoặc chưa cấu hình): {@code {UPLOAD_DIR}/{loai}/{nam}/{thang}/{uuid}.{duoi}}. Tên file gốc KHÔNG bao giờ được dùng để đặt tên trên đĩa, nên không thể ghi đè file khác hay thoát khỏi thư mục upload.
  - `store(MultipartFile file, FileCategory category)` -> `StoredFile`
  - `load(String path)` -> `Resource`
  - `delete(String path)` -> `void`
- **`MailServiceImpl`** (`src/main/java/umastar/service/impl/MailServiceImpl.java`): Triển khai {@link MailService} cho môi trường phát triển (ghi log thay vì gửi SMTP thật).
  - `sendPasswordResetEmail(String toEmail, String fullName, String rawToken, long expiresInMinutes)` -> `void`
- **`MaintenanceServiceImpl`** (`src/main/java/umastar/service/impl/MaintenanceServiceImpl.java`)
  - `cleanupExpiredCredentials()` -> `CleanupResult`
- **`MyTripServiceImpl`** (`src/main/java/umastar/service/impl/MyTripServiceImpl.java`)
  - `getMyTrips(UUID userId, TripStatus status, Integer page, Integer size)` -> `PageResponse<MyTripSummaryResponse>`
  - `getMyTrip(UUID userId, UUID tripId)` -> `MyTripDetailResponse`
- **`NotificationServiceImpl`** (`src/main/java/umastar/service/impl/NotificationServiceImpl.java`)
  - `notify(UUID userId, NotificationType type, String title, String message)` -> `void`
  - `notify(UUID userId, NotificationType type, String title, String message, UUID orderId, UUID tripId)` -> `void`
  - `existsSince(UUID orderId, NotificationType type, String titlePrefix, Instant since)` -> `boolean`
  - `countMyUnread(UUID userId)` -> `long`
  - `markAsRead(UUID userId, UUID notificationId)` -> `NotificationResponse`
  - `markAllAsRead(UUID userId)` -> `MarkAllReadResponse`
- **`OrderApprovalServiceImpl`** (`src/main/java/umastar/service/impl/OrderApprovalServiceImpl.java`)
  - `approveOrder(UUID managerId, UUID orderId, ApproveOrderRequest request)` -> `OrderResponse`: Mọi kiểm tra (trạng thái, người phụ trách) chạy TRƯỚC khi gán dữ liệu và sinh giấy tờ, nên lỗi thì đơn không bị đổi dở.
  - `rejectOrder(UUID orderId, RejectOrderRequest request)` -> `OrderResponse`
  - `assignOrder(UUID orderId, AssignOrderRequest request)` -> `OrderResponse`
- **`OrderFinalCostServiceImpl`** (`src/main/java/umastar/service/impl/OrderFinalCostServiceImpl.java`)
  - `updateFinalCost(UUID orderId, UpdateFinalCostRequest request)` -> `FinalCostResponse`
- **`OrderServiceImpl`** (`src/main/java/umastar/service/impl/OrderServiceImpl.java`)
  - `createOrder(UUID userId, CreateOrderRequest request)` -> `OrderResponse`: Mọi kiểm tra chạy trước khi ghi dữ liệu. Hai yêu cầu cùng lúc đặt cùng một con ngựa có thể cùng vượt qua kiểm tra trùng lịch; đây là giới hạn đã biết, nhân viên sẽ thấy khi duyệt đơn.
  - `updateOrder(UUID userId, UUID orderId, CreateOrderRequest request)` -> `OrderResponse`: Chỉ chủ đơn sửa được và chỉ khi còn PENDING; thứ tự kiểm tra: đơn của mình → trạng thái → toàn bộ quy tắc như lúc tạo.
  - `cancelOrder(UUID userId, Role role, UUID orderId, CancelOrderRequest request)` -> `OrderResponse`: Quyền hủy theo role được kiểm tra sau đồ thị trạng thái: từ IN_TRANSIT trở đi ai cũng nhận 409; từ READY khách hàng nhận 403 còn Manager hủy được. Mọi chuyến PLANNED gắn với đơn sẽ tự động bị hủy theo để giải phóng phương tiện và thông báo.
  - `getOrder(UUID userId, Role role, UUID orderId)` -> `OrderResponse`
- **`RegulationServiceImpl`** (`src/main/java/umastar/service/impl/RegulationServiceImpl.java`)
  - `getRegulation(Role viewerRole, UUID regulationId)` -> `RegulationResponse`
  - `createRegulation(UUID actorId, CreateRegulationRequest request)` -> `RegulationResponse`: Các kiểm tra rẻ chạy trước (loại giấy tờ), sau đó quốc gia và thành phố. Quốc gia có thể đang bị vô hiệu hóa (để chuẩn bị quy định trước); thành phố, nếu có, phải thuộc đúng quốc gia đã chọn.
  - `updateRegulation(UUID actorId, UUID regulationId, UpdateRegulationRequest request)` -> `RegulationResponse`
  - `deactivateRegulation(UUID actorId, UUID regulationId)` -> `void`
- **`ReminderServiceImpl`** (`src/main/java/umastar/service/impl/ReminderServiceImpl.java`)
  - `remindExpiringDocuments()` -> `int`
  - `remindMissingDocuments()` -> `int`
  - `remindPendingOrders()` -> `int`
- **`ReportExportServiceImpl`** (`src/main/java/umastar/service/impl/ReportExportServiceImpl.java`)
  - `exportRevenue(LocalDate from, LocalDate to, String groupBy)` -> `ExportedFile`
  - `exportCosts(LocalDate from, LocalDate to)` -> `ExportedFile`
  - `exportOnTimeDelivery(LocalDate from, LocalDate to)` -> `ExportedFile`
  - `exportSummary()` -> `ExportedFile`
- **`ReportServiceImpl`** (`src/main/java/umastar/service/impl/ReportServiceImpl.java`)
  - `getRevenue(LocalDate from, LocalDate to, String groupBy)` -> `RevenueReportResponse`
  - `getCosts(LocalDate from, LocalDate to)` -> `CostReportResponse`
  - `getOnTimeDelivery(LocalDate from, LocalDate to)` -> `OnTimeDeliveryReportResponse`
  - `getSummary()` -> `SummaryReportResponse`
- **`RouteChangeServiceImpl`** (`src/main/java/umastar/service/impl/RouteChangeServiceImpl.java`)
  - `proposeRouteChange(UUID userId, UUID incidentId, CreateRouteChangeRequest request)` -> `RouteChangeResponse`: Thứ tự kiểm tra: sự cố → Coordinator phụ trách → sự cố chưa đóng → khóa chuyến → chuyến đang chạy → ETA mới → chưa có yêu cầu chờ duyệt.
  - `approve(UUID userId, UUID routeChangeId, DecideRouteChangeRequest request)` -> `RouteChangeResponse`: Thứ tự kiểm tra: khóa yêu cầu → còn PENDING → chuyến đang chạy → ETA chưa qua; áp dụng chuyến + điểm đến + yêu cầu trong một giao dịch.
  - `reject(UUID userId, UUID routeChangeId, DecideRouteChangeRequest request)` -> `RouteChangeResponse`
- **`ScheduledJobs`** (`src/main/java/umastar/service/impl/ScheduledJobs.java`): Các tác vụ chạy nền (Flow 7). Lớp này chỉ điều phối: mỗi tác vụ gọi một service nghiệp vụ, ghi log kết quả và nuốt lỗi để một tác vụ hỏng không làm dừng lịch của các tác vụ khác. Lịch cron tính theo {@code app.jobs.zone}; có thể ghi đè bằng các thuộc tính {@code app.jobs.cleanup-cron}, {@code app.jobs.autoconfirm-cron}, {@code app.jobs.reminder-cron} và chu kỳ quét chuyến {@code app.jobs.trip-monitor-interval-ms}. Tắt tất cả bằng {@code JOBS_ENABLED=false} (nên làm khi chạy nhiều bản sao của ứng dụng vì chưa có khóa phân tán, các tác vụ sẽ chạy lặp ở mỗi bản sao).
  - `cleanupExpiredCredentials()` -> `void`: 03:00 mỗi ngày: dọn refresh token và mã đặt lại mật khẩu quá hạn.
  - `autoConfirmHandovers()` -> `void`: 03:30 mỗi ngày: tự xác nhận các biên bản khách không phản hồi.
  - `sendReminders()` -> `void`: 08:00 mỗi ngày: nhắc giấy tờ sắp hết hạn, giấy tờ còn thiếu và đơn chờ duyệt. Ba việc chạy độc lập nhau.
  - `monitorRunningTrips()` -> `void`
- **`TrackingServiceImpl`** (`src/main/java/umastar/service/impl/TrackingServiceImpl.java`)
  - `getTripTracking(UUID userId, Role role, UUID tripId, Instant since)` -> `TripTrackingResponse`
  - `getOrderTracking(UUID userId, Role role, UUID orderId)` -> `OrderTrackingResponse`
- **`TripAccess`** (`src/main/java/umastar/service/impl/TripAccess.java`): Quy tắc quyền xem dữ liệu theo chuyến / theo đơn dùng chung cho các API chỉ đọc (nhật ký sức khỏe ngựa, theo dõi lộ trình).
- **`TripAssignmentServiceImpl`** (`src/main/java/umastar/service/impl/TripAssignmentServiceImpl.java`)
  - `addAssignment(UUID coordinatorId, UUID tripId, CreateTripAssignmentRequest request)` -> `List<TripAssignmentResponse>`: Thứ tự kiểm tra: chuyến → đúng Coordinator → chuyến còn PLANNED → người được chọn → trùng phân công → trùng lịch; mọi kiểm tra chạy trước khi ghi.
  - `deleteAssignment(UUID coordinatorId, UUID tripId, UUID assignmentId)` -> `List<TripAssignmentResponse>`
- **`TripExecutionServiceImpl`** (`src/main/java/umastar/service/impl/TripExecutionServiceImpl.java`)
  - `startTrip(UUID userId, UUID tripId)` -> `TripResponse`: Thứ tự kiểm tra: chuyến → người gọi được phân công → chuyển trạng thái hợp lệ → đã xác nhận → đơn sẵn sàng → xe sẵn sàng; chỉ ghi sau khi mọi kiểm tra qua.
  - `reportStatusLog(UUID userId, Role role, UUID tripId, CreateTripStatusLogRequest request)` -> `TripStatusLogResponse`: Thứ tự kiểm tra: chuyến → người báo → chuyến đang chạy → loại mốc → điểm dừng → giờ/tọa độ/ảnh → trạng thái & thứ tự điểm dừng; chỉ ghi khi mọi kiểm tra qua.
- **`TripLocationServiceImpl`** (`src/main/java/umastar/service/impl/TripLocationServiceImpl.java`)
  - `updateLocation(UUID userId, UUID tripId, UpdateTripLocationRequest request)` -> `TripLocationResponse`: Thứ tự: chuyến → người gửi được phân công → chuyến đang chạy → giới hạn tần suất → ghi vị trí/lịch sử → cảnh báo tự động.
- **`TripMonitorServiceImpl`** (`src/main/java/umastar/service/impl/TripMonitorServiceImpl.java`)
  - `checkRunningTrips()` -> `TripMonitorResult`
- **`TripServiceImpl`** (`src/main/java/umastar/service/impl/TripServiceImpl.java`)
  - `createTrip(UUID coordinatorId, UUID orderId, CreateTripRequest request)` -> `TripResponse`: Thứ tự kiểm tra: đơn → đúng Coordinator → đơn còn lập chuyến được → lịch → phương tiện; mọi kiểm tra chạy trước khi ghi dữ liệu.
  - `updateTrip(UUID coordinatorId, UUID tripId, CreateTripRequest request)` -> `TripResponse`
  - `confirmTrip(UUID coordinatorId, UUID tripId)` -> `TripResponse`: Thứ tự kiểm tra: chuyến → đúng Coordinator → còn PLANNED → đơn còn lập kế hoạch → chưa xác nhận → đủ điều kiện (gom mọi điểm thiếu vào một lỗi).
  - `cancelTrip(UUID coordinatorId, UUID tripId, CancelTripRequest request)` -> `TripResponse`
- **`TripStopServiceImpl`** (`src/main/java/umastar/service/impl/TripStopServiceImpl.java`)
  - `addStop(UUID coordinatorId, UUID tripId, TripStopRequest request)` -> `List<TripStopResponse>`
  - `updateStop(UUID coordinatorId, UUID tripId, UUID stopId, TripStopRequest request)` -> `List<TripStopResponse>`
  - `deleteStop(UUID coordinatorId, UUID tripId, UUID stopId)` -> `List<TripStopResponse>`
  - `reorderStops(UUID coordinatorId, UUID tripId, ReorderStopsRequest request)` -> `List<TripStopResponse>`: Mỗi phần tử có thể kèm giờ mới; việc kiểm tra chạy trên bản sao mang thứ tự và giờ mới, chỉ khi hợp lệ mới ghi vào entity thật.
- **`TripStopStatusServiceImpl`** (`src/main/java/umastar/service/impl/TripStopStatusServiceImpl.java`)
  - `adjustStopStatus(UUID coordinatorId, UUID tripId, UUID stopId, AdjustStopStatusRequest request)` -> `TripStatusLogResponse`: Thứ tự kiểm tra: chuyến → đúng Coordinator → chuyến đang chạy → điểm dừng → chuyển trạng thái → loại điểm → giờ → thứ tự lộ trình; chỉ ghi khi mọi kiểm tra qua.
- **`UserServiceImpl`** (`src/main/java/umastar/service/impl/UserServiceImpl.java`)
  - `getProfile(UUID userId)` -> `UserResponse`
  - `updateProfile(UUID userId, UpdateProfileRequest request)` -> `UserResponse`
  - `createUser(CreateUserRequest request)` -> `UserResponse`
  - `getUser(UUID userId)` -> `UserResponse`
  - `updateUserStatus(UUID currentUserId, UUID targetUserId, UpdateUserStatusRequest request)` -> `UserResponse`
- **`VehicleServiceImpl`** (`src/main/java/umastar/service/impl/VehicleServiceImpl.java`)
  - `getVehicle(UUID vehicleId)` -> `VehicleResponse`
  - `createVehicle(CreateVehicleRequest request)` -> `VehicleResponse`: Hai yêu cầu tạo cùng biển số chạy song song: ràng buộc {@code uk_vehicles_code_or_plate} của DB sẽ chặn và {@code GlobalExceptionHandler} đổi thành VEHICLE_CODE_ALREADY_EXISTS.
  - `updateVehicle(UUID vehicleId, UpdateVehicleRequest request)` -> `VehicleResponse`: Mọi kiểm tra chạy TRƯỚC khi gán dữ liệu, nên khi báo lỗi thì phương tiện không bị đổi dở.
  - `deleteVehicle(UUID vehicleId)` -> `void`

### Repositories

- **`CityRepository`** (`src/main/java/umastar/repository/CityRepository.java`)
- **`CountryRepository`** (`src/main/java/umastar/repository/CountryRepository.java`)
- **`CustomerRepository`** (`src/main/java/umastar/repository/CustomerRepository.java`)
- **`HandoverRepository`** (`src/main/java/umastar/repository/HandoverRepository.java`)
- **`HorseConditionLogRepository`** (`src/main/java/umastar/repository/HorseConditionLogRepository.java`)
- **`HorseRepository`** (`src/main/java/umastar/repository/HorseRepository.java`)
- **`IncidentRepository`** (`src/main/java/umastar/repository/IncidentRepository.java`)
- **`LegalDocumentRepository`** (`src/main/java/umastar/repository/LegalDocumentRepository.java`)
- **`NotificationRepository`** (`src/main/java/umastar/repository/NotificationRepository.java`)
- **`OrderHorseRepository`** (`src/main/java/umastar/repository/OrderHorseRepository.java`)
- **`CompletedOrderRevenueRow`** (`src/main/java/umastar/repository/projection/CompletedOrderRevenueRow.java`)
- **`DeliveredOrderRow`** (`src/main/java/umastar/repository/projection/DeliveredOrderRow.java`)
- **`DeliveredTripRow`** (`src/main/java/umastar/repository/projection/DeliveredTripRow.java`)
- **`OrderExtraCostRow`** (`src/main/java/umastar/repository/projection/OrderExtraCostRow.java`)
- **`OrderStatusCount`** (`src/main/java/umastar/repository/projection/OrderStatusCount.java`)
- **`TripStatusCount`** (`src/main/java/umastar/repository/projection/TripStatusCount.java`)
- **`RefreshTokenRepository`** (`src/main/java/umastar/repository/RefreshTokenRepository.java`)
- **`RegulationRepository`** (`src/main/java/umastar/repository/RegulationRepository.java`)
- **`ReportRepository`** (`src/main/java/umastar/repository/ReportRepository.java`)
- **`RouteChangeRequestRepository`** (`src/main/java/umastar/repository/RouteChangeRequestRepository.java`)
- **`TransportOrderRepository`** (`src/main/java/umastar/repository/TransportOrderRepository.java`)
- **`TripAssignmentRepository`** (`src/main/java/umastar/repository/TripAssignmentRepository.java`)
- **`TripLocationLogRepository`** (`src/main/java/umastar/repository/TripLocationLogRepository.java`)
- **`TripRepository`** (`src/main/java/umastar/repository/TripRepository.java`)
- **`TripStatusLogRepository`** (`src/main/java/umastar/repository/TripStatusLogRepository.java`)
- **`UserRepository`** (`src/main/java/umastar/repository/UserRepository.java`)
- **`VehicleRepository`** (`src/main/java/umastar/repository/VehicleRepository.java`)

### Resources & Cấu hình

- `src/main/resources/application.properties`
<!-- AUTO-GENERATED-BACKEND:END -->

