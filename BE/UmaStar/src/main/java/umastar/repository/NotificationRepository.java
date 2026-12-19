package umastar.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.Notification;
import umastar.enums.NotificationType;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findByUserId(UUID userId, Pageable pageable);

    Page<Notification> findByUserIdAndReadFalse(UUID userId, Pageable pageable);

    long countByUserIdAndReadFalse(UUID userId);

    /** Chỉ trả về thông báo thuộc đúng người dùng; thông báo của người khác coi như không tồn tại. */
    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

    /** Đánh dấu đã đọc mọi thông báo chưa đọc của một người dùng trong một câu lệnh; trả về số dòng đã đổi. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Notification n set n.read = true, n.readAt = :now, n.updatedAt = :now "
            + "where n.user.id = :userId and n.read = false")
    int markAllRead(@Param("userId") UUID userId, @Param("now") Instant now);

    /** Đơn đã có thông báo loại {@code type} với tiêu đề bắt đầu bằng {@code titlePrefix} được tạo sau thời điểm {@code since} chưa. */
    boolean existsByOrderIdAndTypeAndTitleStartingWithAndCreatedAtAfter(UUID orderId, NotificationType type,
                                                                        String titlePrefix, Instant since);
}
