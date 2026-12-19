package umastar.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Kết quả nhắc khách bổ sung giấy tờ: số giấy tờ chưa nộp ({@code missingCount}) và bị từ chối chờ nộp lại ({@code rejectedCount}) đã được nhắc. */
public record DocumentReminderResponse(UUID orderId, int missingCount, int rejectedCount, Instant remindedAt) {
}
