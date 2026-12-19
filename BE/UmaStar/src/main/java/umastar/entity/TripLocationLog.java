package umastar.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Một điểm trong lịch sử di chuyển của chuyến (hành trình trên bản đồ). Chỉ lưu khi xe di chuyển đủ xa hoặc đã đủ lâu kể từ
 * điểm lưu trước, nên không phải mọi lần cập nhật GPS đều có một dòng ở đây.
 */
@Entity
@Table(name = "trip_location_logs", indexes = {
        @Index(name = "idx_tll_trip", columnList = "trip_id, recorded_at")
})
@Getter @Setter @NoArgsConstructor
public class TripLocationLog extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(name = "speed_kmh")
    private Double speedKmh;

    /** Hướng di chuyển, độ theo chiều kim đồng hồ từ hướng bắc (0 - 360). */
    private Double heading;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    /** Người (Tài xế / Escort) gửi vị trí. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reported_by", nullable = false)
    private User reportedBy;
}
