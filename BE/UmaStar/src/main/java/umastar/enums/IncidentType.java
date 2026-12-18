package umastar.enums;

/**
 * Loại sự cố. {@code ROUTE_DEVIATION} và {@code UNEXPECTED_STOP} do hệ thống tự phát hiện từ GPS (xe lệch tuyến, xe đứng yên lâu
 * ngoài các điểm dừng); các loại còn lại do người thực hiện chuyến báo.
 */
public enum IncidentType {
    VEHICLE_BREAKDOWN,
    TRAFFIC_JAM,
    HORSE_MEDICAL,
    BAD_WEATHER,
    BORDER_CONGESTION,
    ROUTE_DEVIATION,
    UNEXPECTED_STOP
}
