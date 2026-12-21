package umastar.service;

/** Tự xác nhận biên bản bàn giao khi khách không phản hồi (tác vụ chạy nền, Flow 7). */
public interface HandoverAutoConfirmService {

    /**
     * Xác nhận thay khách các biên bản đã bàn giao quá {@code app.jobs.auto-confirm-days} ngày mà chưa được xác nhận: ghi
     * {@code confirmedByCustomer = true} và {@code confirmedAt}, không có đánh giá. Đơn chuyển COMPLETED nếu đơn đang DELIVERED và mọi
     * biên bản của đơn đã được xác nhận. Thông báo khách hàng và Coordinator phụ trách. Mỗi biên bản xử lý trong giao dịch riêng để
     * một lỗi không làm hỏng các biên bản còn lại. Trả về số biên bản đã tự xác nhận.
     */
    int autoConfirmOverdue();
}
