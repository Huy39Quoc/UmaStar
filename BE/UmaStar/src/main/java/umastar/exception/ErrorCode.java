package umastar.exception;

import org.springframework.http.HttpStatus;

/**
 * Ma loi thong nhat. Moi loi gom: ma so (code), thong bao hien thi cho nguoi dung, HTTP status.
 *
 * QUY UOC DAI MA (moi nhom 100 so, khong de trung):
 *   100 AUTH | 200 TOKEN | 300 USER | 400 PASSWORD | 500 FILE | 600 SYSTEM
 *   700 MASTER DATA (Country, City) | 800 VEHICLE | 900 REGULATION
 *   1000 CUSTOMER | 1100 HORSE | 1200 NOTIFICATION | 1300 ORDER | 1400 LEGAL_DOCUMENT | 1500 TRIP
 *   1600 TRIP_STOP, ASSIGNMENT
 *             1700 INCIDENT, ROUTE_CHANGE | 1800 HANDOVER | 1900 REPORT
 *
 * Them loi moi: chon so tiep theo trong dung nhom. ErrorCodeTest se bao loi neu bi trung so.
 */
public enum ErrorCode {

    // ========================= AUTH (100 - 199) =========================
    INVALID_CREDENTIALS(100, "Email hoặc mật khẩu không đúng", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED(101, "Vui lòng đăng nhập để tiếp tục", HttpStatus.UNAUTHORIZED),
    FORBIDDEN(102, "Bạn không có quyền thực hiện chức năng này", HttpStatus.FORBIDDEN),
    ACCOUNT_LOCKED(103, "Tài khoản tạm thời bị khóa do đăng nhập sai nhiều lần. Vui lòng thử lại sau", HttpStatus.LOCKED),
    ACCOUNT_DISABLED(104, "Tài khoản đã bị vô hiệu hóa", HttpStatus.FORBIDDEN),

    // ========================= TOKEN (200 - 299) =========================
    INVALID_TOKEN(200, "Phiên đăng nhập không hợp lệ", HttpStatus.UNAUTHORIZED),
    TOKEN_EXPIRED(201, "Phiên đăng nhập đã hết hạn", HttpStatus.UNAUTHORIZED),
    INVALID_REFRESH_TOKEN(202, "Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại", HttpStatus.UNAUTHORIZED),
    REFRESH_TOKEN_REVOKED(203, "Phiên đăng nhập đã bị thu hồi. Vui lòng đăng nhập lại", HttpStatus.UNAUTHORIZED),
    INVALID_RESET_TOKEN(204, "Mã đặt lại mật khẩu không hợp lệ hoặc đã hết hạn", HttpStatus.BAD_REQUEST),

    // ========================= USER (300 - 399) =========================
    USER_NOT_FOUND(300, "Không tìm thấy người dùng", HttpStatus.NOT_FOUND),
    EMAIL_ALREADY_EXISTS(301, "Email đã được sử dụng", HttpStatus.CONFLICT),
    INVALID_STAFF_ROLE(302, "Vai trò nhân viên không hợp lệ", HttpStatus.BAD_REQUEST),
    CANNOT_DEACTIVATE_SELF(303, "Bạn không thể tự vô hiệu hóa tài khoản của mình", HttpStatus.CONFLICT),
    LAST_MANAGER_PROTECTED(304, "Không thể vô hiệu hóa quản lý điều hành cuối cùng của hệ thống", HttpStatus.CONFLICT),

    // ========================= PASSWORD (400 - 499) =========================
    INVALID_OLD_PASSWORD(400, "Mật khẩu hiện tại không đúng", HttpStatus.BAD_REQUEST),
    NEW_PASSWORD_SAME_AS_OLD(401, "Mật khẩu mới phải khác mật khẩu cũ", HttpStatus.BAD_REQUEST),
    PASSWORD_MISMATCH(402, "Mật khẩu xác nhận không khớp", HttpStatus.BAD_REQUEST),

    // ========================= FILE (500 - 599) =========================
    // 413 va 422: dung valueOf(int) vi ten hang so cua Spring doi giua cac phien ban (PAYLOAD_TOO_LARGE, UNPROCESSABLE_ENTITY)
    FILE_TOO_LARGE(500, "File vượt quá dung lượng cho phép", HttpStatus.valueOf(413)),
    UNSUPPORTED_FILE_TYPE(501, "Định dạng file không được hỗ trợ", HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    INVALID_FILE_NAME(502, "Tên file không hợp lệ", HttpStatus.BAD_REQUEST),
    FILE_NOT_FOUND(503, "Không tìm thấy file", HttpStatus.NOT_FOUND),
    FILE_STORAGE_ERROR(504, "Không thể lưu hoặc đọc file, vui lòng thử lại sau", HttpStatus.INTERNAL_SERVER_ERROR),

    // ========================= SYSTEM (600 - 699) =========================
    INTERNAL_SERVER_ERROR(600, "Lỗi hệ thống, vui lòng thử lại sau", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_REQUEST(601, "Yêu cầu không hợp lệ", HttpStatus.BAD_REQUEST),
    VALIDATION_FAILED(602, "Dữ liệu nhập chưa hợp lệ", HttpStatus.BAD_REQUEST),
    METHOD_NOT_ALLOWED(603, "Phương thức HTTP không được hỗ trợ", HttpStatus.METHOD_NOT_ALLOWED),
    UNSUPPORTED_MEDIA_TYPE(604, "Content-Type không được hỗ trợ", HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    RESOURCE_NOT_FOUND(605, "Không tìm thấy dữ liệu yêu cầu", HttpStatus.NOT_FOUND),
    CONCURRENT_UPDATE(606, "Dữ liệu vừa được người khác cập nhật. Vui lòng tải lại và thử lại", HttpStatus.CONFLICT),
    DATA_INTEGRITY_VIOLATION(607, "Dữ liệu bị trùng hoặc vi phạm ràng buộc", HttpStatus.CONFLICT),
    RESOURCE_IN_USE(608, "Dữ liệu này đang được sử dụng nên không thể xóa. Hãy vô hiệu hóa thay thế", HttpStatus.CONFLICT),
    INVALID_STATE_TRANSITION(609, "Không thể chuyển sang trạng thái này", HttpStatus.CONFLICT),
    BUSINESS_RULE_VIOLATION(610, "Vi phạm quy tắc nghiệp vụ", HttpStatus.valueOf(422)),
    TOO_MANY_REQUESTS(611, "Thao tác quá nhanh, vui lòng thử lại sau", HttpStatus.TOO_MANY_REQUESTS),

    // ========================= MASTER DATA: COUNTRY, CITY (700 - 799) =========================
    COUNTRY_NOT_FOUND(700, "Không tìm thấy quốc gia", HttpStatus.NOT_FOUND),
    COUNTRY_CODE_ALREADY_EXISTS(701, "Mã quốc gia đã tồn tại", HttpStatus.CONFLICT),
    HOME_COUNTRY_ALREADY_EXISTS(702, "Hệ thống chỉ được có một quốc gia sở tại", HttpStatus.CONFLICT),
    CITY_NOT_FOUND(703, "Không tìm thấy thành phố", HttpStatus.NOT_FOUND),
    CITY_NAME_ALREADY_EXISTS(704, "Tên thành phố đã tồn tại trong quốc gia này", HttpStatus.CONFLICT),
    CITY_NOT_IN_COUNTRY(705, "Thành phố không thuộc quốc gia đã chọn", HttpStatus.BAD_REQUEST),
    INVALID_TIMEZONE(706, "Múi giờ không hợp lệ", HttpStatus.BAD_REQUEST),
    COUNTRY_NOT_PARTNER(707, "Quốc gia này chưa nằm trong danh sách hợp tác", HttpStatus.BAD_REQUEST),

    // ========================= VEHICLE (800 - 899) =========================
    VEHICLE_NOT_FOUND(800, "Không tìm thấy phương tiện", HttpStatus.NOT_FOUND),
    VEHICLE_CODE_ALREADY_EXISTS(801, "Biển số hoặc mã phương tiện đã tồn tại", HttpStatus.CONFLICT),
    VEHICLE_IN_USE(802, "Phương tiện đang gắn với chuyến vận chuyển nên không thể xóa hoặc chuyển sang bảo trì", HttpStatus.CONFLICT),
    VEHICLE_NOT_AVAILABLE(803, "Phương tiện hiện không sẵn sàng", HttpStatus.CONFLICT),

    // ========================= REGULATION (900 - 999) =========================
    REGULATION_NOT_FOUND(900, "Không tìm thấy quy định", HttpStatus.NOT_FOUND),
    REGULATION_DOCS_REQUIRED(901, "Quy định phải có ít nhất một loại giấy tờ bắt buộc", HttpStatus.BAD_REQUEST),

    // ========================= CUSTOMER (1000 - 1099) =========================
    CUSTOMER_NOT_FOUND(1000, "Không tìm thấy khách hàng", HttpStatus.NOT_FOUND),

    // ========================= HORSE (1100 - 1199) =========================
    HORSE_NOT_FOUND(1100, "Không tìm thấy ngựa hoặc ngựa không thuộc về bạn", HttpStatus.NOT_FOUND),
    MICROCHIP_ALREADY_EXISTS(1101, "Số microchip đã tồn tại trong hệ thống", HttpStatus.CONFLICT),
    HORSE_IN_ACTIVE_ORDER(1102, "Ngựa đang nằm trong đơn vận chuyển chưa hoàn tất", HttpStatus.CONFLICT),

    // ========================= NOTIFICATION (1200 - 1299) =========================
    NOTIFICATION_NOT_FOUND(1200, "Không tìm thấy thông báo", HttpStatus.NOT_FOUND),

    // ========================= ORDER (1300 - 1399) =========================
    ORDER_INVALID_STATUS_TRANSITION(1300, "Không thể chuyển đơn vận chuyển sang trạng thái này", HttpStatus.CONFLICT),
    ORDER_INVALID_ROUTE(1301, "Tuyến vận chuyển không hợp lệ", HttpStatus.BAD_REQUEST),
    ORDER_INVALID_SCHEDULE(1302, "Lịch vận chuyển không hợp lệ", HttpStatus.BAD_REQUEST),
    ORDER_HORSE_SCHEDULE_CONFLICT(1303, "Ngựa đã nằm trong đơn vận chuyển khác trùng thời gian", HttpStatus.CONFLICT),
    ORDER_INVALID_PHOTO_URL(1304, "Ảnh minh chứng của ngựa không hợp lệ", HttpStatus.BAD_REQUEST),
    ORDER_NOT_FOUND(1305, "Không tìm thấy đơn vận chuyển hoặc đơn không thuộc về bạn", HttpStatus.NOT_FOUND),
    ORDER_NOT_EDITABLE(1306, "Đơn vận chuyển chỉ được sửa khi đang chờ duyệt", HttpStatus.CONFLICT),
    ORDER_CANCEL_NOT_ALLOWED(1307, "Bạn không thể hủy đơn ở trạng thái này, vui lòng liên hệ Logistics Manager", HttpStatus.FORBIDDEN),
    ORDER_INVALID_ASSIGNEE(1308, "Người được phân công không hợp lệ", HttpStatus.BAD_REQUEST),
    ORDER_NOT_ASSIGNABLE(1309, "Chỉ phân công được đơn đã duyệt và chưa kết thúc", HttpStatus.CONFLICT),

    // ========================= LEGAL_DOCUMENT (1400 - 1499) =========================
    DOCUMENT_INVALID_STATUS_TRANSITION(1400, "Không thể chuyển giấy tờ sang trạng thái này", HttpStatus.CONFLICT),
    DOCUMENT_NOT_FOUND(1401, "Không tìm thấy giấy tờ hoặc giấy tờ không thuộc về bạn", HttpStatus.NOT_FOUND),
    DOCUMENT_ORDER_NOT_PROCESSING(1402, "Chỉ tải giấy tờ lên khi đơn đang xử lý giấy tờ", HttpStatus.CONFLICT),
    DOCUMENT_INVALID_DATES(1403, "Ngày cấp hoặc ngày hết hạn của giấy tờ không hợp lệ", HttpStatus.BAD_REQUEST),
    DOCUMENT_OTHER_DESCRIPTION_REQUIRED(1404, "Giấy tờ loại OTHER cần mô tả loại giấy tờ", HttpStatus.BAD_REQUEST),
    DOCUMENT_REJECT_REASON_REQUIRED(1405, "Vui lòng nhập lý do từ chối giấy tờ", HttpStatus.BAD_REQUEST),
    DOCUMENT_NOTHING_TO_REMIND(1406, "Đơn không còn giấy tờ nào cần khách hàng bổ sung", HttpStatus.CONFLICT),
    DOCUMENT_REMINDER_TOO_SOON(1407, "Đơn này đã được nhắc bổ sung giấy tờ trong vòng 24 giờ qua", HttpStatus.TOO_MANY_REQUESTS),

    // ========================= TRIP (1500 - 1599) =========================
    TRIP_NOT_FOUND(1500, "Không tìm thấy chuyến", HttpStatus.NOT_FOUND),
    TRIP_ORDER_NOT_PLANNABLE(1501, "Chỉ lập chuyến cho đơn đã duyệt và chưa bắt đầu vận chuyển", HttpStatus.CONFLICT),
    TRIP_NOT_ASSIGNED_COORDINATOR(1502, "Bạn không phải điều phối viên được phân công cho đơn này", HttpStatus.FORBIDDEN),
    TRIP_VEHICLE_UNAVAILABLE(1503, "Phương tiện hiện không sẵn sàng", HttpStatus.CONFLICT),
    TRIP_VEHICLE_CAPACITY_EXCEEDED(1504, "Phương tiện không đủ sức chứa cho số ngựa của đơn", HttpStatus.BAD_REQUEST),
    TRIP_VEHICLE_SCHEDULE_CONFLICT(1505, "Phương tiện đã có chuyến khác trùng thời gian", HttpStatus.CONFLICT),
    TRIP_INVALID_SCHEDULE(1506, "Lịch trình của chuyến không hợp lệ", HttpStatus.BAD_REQUEST),
    TRIP_NOT_EDITABLE(1507, "Chỉ sửa hoặc hủy được chuyến đang ở trạng thái đã lên kế hoạch", HttpStatus.CONFLICT),
    TRIP_ALREADY_CONFIRMED(1508, "Chuyến đã được xác nhận", HttpStatus.CONFLICT),
    TRIP_NOT_CONFIRMABLE(1509, "Kế hoạch chuyến chưa đủ điều kiện xác nhận", HttpStatus.CONFLICT),
    TRIP_INVALID_STATUS_TRANSITION(1510, "Không thể chuyển trạng thái chuyến", HttpStatus.CONFLICT),
    TRIP_ORDER_NOT_READY(1511, "Đơn chưa sẵn sàng vận chuyển (hồ sơ chưa hoàn tất)", HttpStatus.CONFLICT),
    TRIP_NOT_CONFIRMED(1512, "Chuyến chưa được xác nhận kế hoạch", HttpStatus.CONFLICT),
    TRIP_NOT_ASSIGNED_STAFF(1513, "Bạn không được phân công cho chuyến này", HttpStatus.FORBIDDEN),
    TRIP_NOT_IN_PROGRESS(1514, "Chỉ báo cáo mốc cho chuyến đang chạy", HttpStatus.CONFLICT),
    TRIP_HORSE_NOT_IN_ORDER(1515, "Ngựa không thuộc đơn vận chuyển của chuyến này", HttpStatus.BAD_REQUEST),
    HORSE_CONDITION_INVALID(1516, "Nhật ký sức khỏe ngựa không hợp lệ", HttpStatus.BAD_REQUEST),
    HORSE_CONDITION_STAGE_INVALID(1517, "Không thể ghi nhật ký sức khỏe ngựa ở giai đoạn này với trạng thái hiện tại của chuyến", HttpStatus.CONFLICT),

    // ========================= TRIP_STOP, ASSIGNMENT (1600 - 1699) =========================
    TRIP_STOP_NOT_FOUND(1600, "Không tìm thấy điểm dừng của chuyến", HttpStatus.NOT_FOUND),
    TRIP_STOP_INVALID(1601, "Điểm dừng của chuyến không hợp lệ", HttpStatus.BAD_REQUEST),
    TRIP_STOP_OUT_OF_ORDER(1602, "Cần báo các điểm dừng trước đó trước", HttpStatus.CONFLICT),
    TRIP_STATUS_LOG_INVALID(1603, "Mốc lộ trình báo cáo không hợp lệ", HttpStatus.BAD_REQUEST),
    TRIP_STATUS_LOG_DUPLICATE(1604, "Mốc lộ trình này đã được báo cáo", HttpStatus.CONFLICT),
    TRIP_STOP_INVALID_TRANSITION(1605, "Không thể đổi điểm dừng sang trạng thái này", HttpStatus.CONFLICT),

    // Phân công Tài xế / Escort cho chuyến (dải 1610 - 1619; 1602 - 1609 dành cho điểm dừng)
    TRIP_ASSIGNMENT_NOT_FOUND(1610, "Không tìm thấy phân công của chuyến", HttpStatus.NOT_FOUND),
    TRIP_ASSIGNEE_INVALID(1611, "Người được phân công cho chuyến không hợp lệ", HttpStatus.BAD_REQUEST),
    TRIP_ASSIGNEE_ALREADY_ASSIGNED(1612, "Người này đã được phân công vai trò này trên chuyến", HttpStatus.CONFLICT),
    TRIP_ASSIGNEE_SCHEDULE_CONFLICT(1613, "Người này đã được phân công cho chuyến khác trùng thời gian", HttpStatus.CONFLICT),

    // ========================= INCIDENT, ROUTE_CHANGE (1700 - 1799) =========================
    INCIDENT_NOT_FOUND(1700, "Không tìm thấy sự cố", HttpStatus.NOT_FOUND),
    INCIDENT_INVALID(1701, "Thông tin sự cố không hợp lệ", HttpStatus.BAD_REQUEST),
    INCIDENT_TRIP_NOT_IN_PROGRESS(1702, "Chỉ báo cáo sự cố cho chuyến đang chạy", HttpStatus.CONFLICT),
    INCIDENT_INVALID_STATUS_TRANSITION(1703, "Không thể chuyển sự cố sang trạng thái này", HttpStatus.CONFLICT),
    INCIDENT_RESOLUTION_REQUIRED(1704, "Vui lòng nhập ghi chú xử lý khi đóng sự cố", HttpStatus.BAD_REQUEST),

    ROUTE_CHANGE_NOT_FOUND(1710, "Không tìm thấy yêu cầu đổi lộ trình", HttpStatus.NOT_FOUND),
    ROUTE_CHANGE_INVALID(1711, "Đề xuất đổi lộ trình không hợp lệ", HttpStatus.BAD_REQUEST),
    ROUTE_CHANGE_ALREADY_PENDING(1712, "Chuyến này đang có một yêu cầu đổi lộ trình chờ duyệt", HttpStatus.CONFLICT),
    ROUTE_CHANGE_NOT_PENDING(1713, "Yêu cầu đổi lộ trình đã được xử lý", HttpStatus.CONFLICT),
    ROUTE_CHANGE_INCIDENT_CLOSED(1714, "Sự cố đã được xử lý xong nên không đề xuất đổi lộ trình", HttpStatus.CONFLICT),
    ROUTE_CHANGE_DECISION_NOTE_REQUIRED(1715, "Vui lòng nhập lý do từ chối đổi lộ trình", HttpStatus.BAD_REQUEST),

    // ========================= HANDOVER (1800 - 1899) =========================
    HANDOVER_NOT_FOUND(1800, "Không tìm thấy biên bản bàn giao", HttpStatus.NOT_FOUND),
    HANDOVER_INVALID(1801, "Thông tin bàn giao không hợp lệ", HttpStatus.BAD_REQUEST),
    HANDOVER_DESTINATION_NOT_ARRIVED(1802, "Chuyến chưa đến điểm đích nên chưa thể bàn giao", HttpStatus.CONFLICT),
    HANDOVER_ALREADY_EXISTS(1803, "Chuyến này đã có biên bản bàn giao", HttpStatus.CONFLICT),
    HANDOVER_ALREADY_CONFIRMED(1804, "Biên bản bàn giao đã được khách hàng xác nhận", HttpStatus.CONFLICT),
    ORDER_FINAL_COST_NOT_ALLOWED(1805, "Chỉ chốt chi phí thực tế cho đơn đã giao hoặc đã hoàn tất", HttpStatus.CONFLICT),

    // ========================= REPORT (1900 - 1999) =========================
    REPORT_INVALID_RANGE(1900, "Khoảng thời gian báo cáo không hợp lệ", HttpStatus.BAD_REQUEST),
    REPORT_INVALID_GROUP_BY(1901, "Cách gom nhóm báo cáo không hợp lệ", HttpStatus.BAD_REQUEST);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}