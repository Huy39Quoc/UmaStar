package umastar.service;

import umastar.dto.request.CancelOrderRequest;
import umastar.dto.request.CreateOrderRequest;
import umastar.dto.response.OrderResponse;
import umastar.dto.response.OrderSummaryResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.OrderStatus;
import umastar.enums.Role;
import umastar.enums.TransportType;

import java.time.LocalDate;
import java.util.UUID;

/** Nghiệp vụ đơn vận chuyển (Flow 1). Quyền theo role do controller kiểm tra, service lo phạm vi dữ liệu và quy tắc nghiệp vụ. */
public interface OrderService {

    /**
     * Khách hàng đang đăng nhập tạo đơn mới ở trạng thái PENDING. Hệ thống tự gán loại đơn và mã đơn, và kiểm tra:
     * quốc gia/thành phố hợp lệ và không trùng điểm đi–đến, lịch khởi hành/đến hợp lệ và đặt trước đủ số ngày quy định,
     * ngựa thuộc khách hàng, không trùng lịch với đơn đang hoạt động khác, mỗi ngựa có ảnh minh chứng hợp lệ.
     */
    OrderResponse createOrder(UUID userId, CreateOrderRequest request);

    /**
     * Danh sách đơn có lọc theo trạng thái, loại đơn, khoảng ngày khởi hành (theo ngày UTC, gồm cả hai đầu), từ khóa
     * (mã đơn, tên khách hàng, tên hoặc microchip ngựa) và phân trang. Khách hàng luôn bị giới hạn trong đơn của mình
     * (bỏ qua {@code customerId}); nhân viên thấy mọi đơn và có thể lọc thêm theo {@code customerId}.
     */
    PageResponse<OrderSummaryResponse> searchOrders(UUID userId, Role role, OrderStatus status, TransportType transportType,
                                                    LocalDate departureFrom, LocalDate departureTo, String keyword,
                                                    UUID customerId, Integer page, Integer size, String sort);

    /** Chi tiết đơn kèm ngựa và ảnh; khách hàng xem đơn của người khác sẽ nhận ORDER_NOT_FOUND. */
    OrderResponse getOrder(UUID userId, Role role, UUID orderId);

    /**
     * Khách hàng sửa đơn của mình, chỉ khi đơn còn PENDING (ORDER_NOT_EDITABLE nếu khác). Thay thế toàn bộ nội dung đơn
     * và áp lại mọi kiểm tra như lúc tạo; ngựa của chính đơn này không bị tính là trùng lịch với bản thân nó.
     */
    OrderResponse updateOrder(UUID userId, UUID orderId, CreateOrderRequest request);

    /**
     * Hủy đơn kèm lý do. Khách hàng chỉ hủy được đơn của mình khi đơn ở PENDING/APPROVED/DOC_PROCESSING (từ READY là
     * ORDER_CANCEL_NOT_ALLOWED); Logistics Manager hủy được mọi đơn chưa vận chuyển và khách hàng sẽ nhận thông báo.
     * Từ IN_TRANSIT trở đi không ai hủy được (ORDER_INVALID_STATUS_TRANSITION).
     */
    OrderResponse cancelOrder(UUID userId, Role role, UUID orderId, CancelOrderRequest request);
}
