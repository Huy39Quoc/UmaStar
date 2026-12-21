package umastar.repository.projection;

import java.math.BigDecimal;
import java.util.UUID;

/** Tổng chi phí phát sinh đã được duyệt (đổi lộ trình APPROVED) của một đơn. */
public record OrderExtraCostRow(UUID orderId, BigDecimal extraCost) {
}
