package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateTripStatusLogRequest;
import umastar.dto.response.TripStatusLogResponse;
import umastar.entity.Trip;
import umastar.entity.TripStatusLog;
import umastar.entity.TripStop;
import umastar.entity.User;
import umastar.enums.TripLogStatus;

import java.time.Instant;

/** Chuyển đổi Entity ↔ DTO cho nhật ký mốc lộ trình. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. */
@Component
public class TripStatusLogMapper {

    /** Dựng nhật ký từ báo cáo đã được kiểm tra; {@code reportedAt} là giờ đã chuẩn hóa (không còn null). */
    public TripStatusLog toNewLog(Trip trip, TripStop stop, User reporter, boolean manual,
                                  Instant reportedAt, CreateTripStatusLogRequest request) {
        TripStatusLog log = new TripStatusLog();
        log.setTrip(trip);
        log.setStop(stop);
        log.setStatus(request.status());
        log.setReportedBy(reporter);
        log.setReportedAt(reportedAt);
        log.setLatitude(request.latitude());
        log.setLongitude(request.longitude());
        log.setManual(manual);
        log.setPhotoUrl(request.photoUrl());
        log.setNote(request.note());
        return log;
    }

    /** Nhật ký do Coordinator điều chỉnh thủ công ({@code manual=true}); {@code reason} được lưu vào ghi chú để truy vết. */
    public TripStatusLog toManualLog(Trip trip, TripStop stop, User coordinator, TripLogStatus status,
                                     Instant reportedAt, String reason) {
        TripStatusLog log = new TripStatusLog();
        log.setTrip(trip);
        log.setStop(stop);
        log.setStatus(status);
        log.setReportedBy(coordinator);
        log.setReportedAt(reportedAt);
        log.setManual(true);
        log.setNote(reason);
        return log;
    }

    public TripStatusLogResponse toResponse(TripStatusLog log) {
        TripStop stop = log.getStop();
        User reporter = log.getReportedBy();
        return new TripStatusLogResponse(
                log.getId(),
                log.getTrip().getId(),
                stop == null ? null : stop.getId(),
                stop == null ? null : stop.getStopType(),
                stop == null ? null : stop.getLocationName(),
                log.getStatus(),
                reporter.getId(),
                reporter.getFullName(),
                log.getReportedAt(),
                log.getLatitude(),
                log.getLongitude(),
                log.isManual(),
                log.getPhotoUrl(),
                log.getNote(),
                stop == null ? null : stop.getStatus(),
                log.getTrip().getStatus()
        );
    }
}
