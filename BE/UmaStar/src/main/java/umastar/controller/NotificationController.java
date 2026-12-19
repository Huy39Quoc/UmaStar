package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.response.MarkAllReadResponse;
import umastar.dto.response.NotificationResponse;
import umastar.dto.response.PageResponse;
import umastar.dto.response.UnreadCountResponse;
import umastar.security.SecurityUtils;
import umastar.service.NotificationService;

import java.util.UUID;

/** API thông báo của chính người dùng đang đăng nhập (mọi role); không có API tạo thông báo vì chỉ hệ thống gửi. */
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Thông báo nội bộ — [Mọi role đã đăng nhập, chỉ thấy thông báo của mình]")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** Danh sách thông báo của tôi, mới nhất trước; {@code unreadOnly=true} chỉ lấy thông báo chưa đọc. */
    @Operation(summary = "Danh sách thông báo của tôi",
            description = "Quyền truy cập: Mọi role đã đăng nhập (chỉ thấy thông báo của chính mình, mới nhất trước, phân trang).")
    @GetMapping
    public PageResponse<NotificationResponse> getMyNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return notificationService.getMyNotifications(SecurityUtils.getCurrentUserId(), unreadOnly, page, size);
    }

    /** Số thông báo chưa đọc của tôi. */
    @Operation(summary = "Đếm thông báo chưa đọc",
            description = "Quyền truy cập: Mọi role đã đăng nhập.")
    @GetMapping("/unread-count")
    public UnreadCountResponse getUnreadCount() {
        return new UnreadCountResponse(notificationService.countMyUnread(SecurityUtils.getCurrentUserId()));
    }

    /** Đánh dấu một thông báo đã đọc; thông báo của người khác trả 404. */
    @Operation(summary = "Đánh dấu một thông báo đã đọc",
            description = "Quyền truy cập: Mọi role đã đăng nhập, chỉ với thông báo của chính mình (của người khác trả 404). "
                    + "Gọi lại với thông báo đã đọc vẫn thành công.")
    @PatchMapping("/{id}/read")
    public NotificationResponse markAsRead(@PathVariable UUID id) {
        return notificationService.markAsRead(SecurityUtils.getCurrentUserId(), id);
    }

    /** Đánh dấu đã đọc toàn bộ thông báo chưa đọc của tôi. */
    @Operation(summary = "Đánh dấu tất cả đã đọc",
            description = "Quyền truy cập: Mọi role đã đăng nhập. Trả về số thông báo vừa được chuyển sang đã đọc.")
    @PatchMapping("/read-all")
    public MarkAllReadResponse markAllAsRead() {
        return notificationService.markAllAsRead(SecurityUtils.getCurrentUserId());
    }
}
