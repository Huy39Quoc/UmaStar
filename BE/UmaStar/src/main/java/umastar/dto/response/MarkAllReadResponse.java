package umastar.dto.response;

/** Kết quả đánh dấu đã đọc tất cả: {@code updatedCount} là số thông báo thực sự vừa chuyển từ chưa đọc sang đã đọc. */
public record MarkAllReadResponse(int updatedCount) {
}
