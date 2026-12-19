package umastar.dto.response;

import umastar.enums.IncidentType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Kết quả ghi nhận vị trí. {@code historyRecorded} cho biết điểm này có được lưu vào lịch sử di chuyển không (xe chưa đi đủ xa và
 * chưa đủ lâu thì chỉ cập nhật vị trí hiện tại). {@code alerts} là các cảnh báo tự động vừa được phát do lần cập nhật này.
 */
public record TripLocationResponse(
        UUID tripId,
        double latitude,
        double longitude,
        Double speedKmh,
        Double heading,
        Instant recordedAt,
        boolean historyRecorded,
        List<IncidentType> alerts) {
}
