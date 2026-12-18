package umastar.enums;

public enum IncidentType {
    VEHICLE_BREAKDOWN,
    TRAFFIC_JAM,
    HORSE_MEDICAL,
    BAD_WEATHER,
    BORDER_CONGESTION,
    /** Hệ thống tự phát hiện từ GPS: xe lệch khỏi tuyến dự kiến. */
    ROUTE_DEVIATION,
    /** Hệ thống tự phát hiện từ GPS: xe đứng yên lâu ngoài các điểm dừng của lịch trình. */
    UNEXPECTED_STOP
}
