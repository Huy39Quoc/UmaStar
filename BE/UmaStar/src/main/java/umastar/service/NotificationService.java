package umastar.service;

import umastar.dto.response.MarkAllReadResponse;
import umastar.dto.response.NotificationResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.NotificationType;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

/**
 * Thông báo nội bộ. Nhóm {@code notify*} dành cho các service nghiệp vụ khác (đơn, chuyến, giấy tờ, sự cố...) gọi để
 * tạo thông báo; chúng chạy chung giao dịch của nơi gọi nên nghiệp vụ bị hủy thì thông báo cũng không được lưu.
 * Các phương thức còn lại phục vụ người dùng đọc thông báo của chính mình.
 */
public interface NotificationService {

    /** Gửi một thông báo không gắn với đơn hay chuyến cho một người dùng. */
    void notify(UUID userId, NotificationType type, String title, String message);

    /**
     * Gửi một thông báo cho một người dùng, gắn với đơn ({@code orderId}) và/hoặc chuyến ({@code tripId}) nếu có (có thể null).
     * Tiêu đề bắt buộc (quá 200 ký tự sẽ bị cắt bớt); người dùng, đơn và chuyến phải tồn tại.
     */
    void notify(UUID userId, NotificationType type, String title, String message, UUID orderId, UUID tripId);

    /** Gửi cùng một thông báo cho nhiều người dùng; phần tử null hoặc trùng được bỏ qua. */
    void notifyUsers(Collection<UUID> userIds, NotificationType type, String title, String message,
                     UUID orderId, UUID tripId);

    /** Danh sách thông báo của chính người dùng, mới nhất trước; {@code unreadOnly = true} chỉ lấy thông báo chưa đọc. */
    PageResponse<NotificationResponse> getMyNotifications(UUID userId, boolean unreadOnly, Integer page, Integer size);

    long countMyUnread(UUID userId);

    /**
     * Đánh dấu một thông báo đã đọc. Thông báo của người khác hoặc không tồn tại đều báo NOTIFICATION_NOT_FOUND.
     * Gọi lại với thông báo đã đọc là hợp lệ và giữ nguyên thời điểm đọc đầu tiên.
     */
    NotificationResponse markAsRead(UUID userId, UUID notificationId);

    /** Đánh dấu đã đọc toàn bộ thông báo chưa đọc của người dùng. */
    MarkAllReadResponse markAllAsRead(UUID userId);

    /**
     * Đơn {@code orderId} đã có thông báo loại {@code type} với tiêu đề bắt đầu bằng {@code titlePrefix} từ thời điểm {@code since}
     * trở lại đây chưa. Dùng để giới hạn tần suất các thông báo nhắc nhở.
     */
    boolean existsSince(UUID orderId, NotificationType type, String titlePrefix, Instant since);
}
