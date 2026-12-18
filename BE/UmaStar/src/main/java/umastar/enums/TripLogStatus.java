package umastar.enums;

/**
 * Mốc nhật ký của chuyến. {@code DEPARTED} do bắt đầu chuyến ghi, {@code DELIVERED} do bàn giao ghi; {@code STOP_SKIPPED} và
 * {@code STOP_REVERTED} chỉ xuất hiện khi Coordinator điều chỉnh thủ công trạng thái điểm dừng.
 */
public enum TripLogStatus {
    DEPARTED,
    ARRIVED_STOP,
    CUSTOMS_CLEARED,
    DELIVERED,
    STOP_SKIPPED,
    STOP_REVERTED
}
