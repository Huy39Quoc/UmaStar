package umastar.service;

/**
 * Nhắc nhở định kỳ (tác vụ chạy nền, Flow 7). Mỗi phương thức trả về số thông báo đã gửi. Việc chống gửi trùng dựa trên
 * {@link NotificationService#existsSince}: cùng một đơn, cùng loại nhắc nhở và cùng mức (7 hoặc 3 ngày) chỉ được nhắc một lần
 * trong khoảng thời gian của mức đó.
 */
public interface ReminderService {

    /**
     * Nhắc giấy tờ sắp hết hạn: các giấy tờ đã nộp hoặc được duyệt của đơn đang hoạt động (APPROVED, DOC_PROCESSING, READY, IN_TRANSIT)
     * có hạn trong 7 ngày tới. Mỗi đơn một thông báo gom các giấy tờ, mức 7 ngày hoặc 3 ngày theo giấy tờ hết hạn sớm nhất; gửi cho
     * khách hàng và Specialist phụ trách (DOC_REQUIRED).
     */
    int remindExpiringDocuments();

    /**
     * Nhắc bổ sung giấy tờ: đơn còn ở APPROVED hoặc DOC_PROCESSING (chưa sẵn sàng) mà giờ khởi hành mong muốn trong 7 ngày tới, mức
     * 7 hoặc 3 ngày trước khởi hành; gửi cho khách hàng và Specialist phụ trách (DOC_REQUIRED).
     */
    int remindMissingDocuments();

    /** Nhắc các Manager đang hoạt động duyệt các đơn PENDING chờ quá {@code app.jobs.pending-order-reminder-days} ngày (ORDER_UPDATE). */
    int remindPendingOrders();
}
