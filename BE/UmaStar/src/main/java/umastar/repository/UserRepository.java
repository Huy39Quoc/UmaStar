package umastar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import umastar.entity.User;
import umastar.enums.Role;
import umastar.enums.UserStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import java.time.Instant;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    /** Tim theo email, khong phan biet hoa thuong (dung cho dang nhap). */
    Optional<User> findByEmailIgnoreCase(String email);

    /** Kiem tra email da duoc dung chua (dung khi dang ky, tao nhan vien). */
    boolean existsByEmailIgnoreCase(String email);

    /** Tim user theo SHA-256 hash cua reset token (dung cho dat lai mat khau). */
    Optional<User> findByResetTokenHash(String resetTokenHash);

    /** Da co user nao mang role nay chua (dung de seed Manager dau tien). */
    boolean existsByRole(Role role);

    /** Dem so user theo role va trang thai (dung de bao ve Manager cuoi cung). */
    long countByRoleAndStatus(Role role, UserStatus status);

    /** Id của những người dùng có vai trò và trạng thái cho trước (để gửi thông báo cho cả một nhóm vai trò). */
    @Query("select u.id from User u where u.role = :role and u.status = :status")
    List<UUID> findIdsByRoleAndStatus(@Param("role") Role role, @Param("status") UserStatus status);

    /** Xóa mã đặt lại mật khẩu đã quá hạn (hash, hạn dùng, thời điểm yêu cầu) khỏi người dùng; trả về số tài khoản đã dọn. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update User u set u.resetTokenHash = null, u.resetTokenExpiresAt = null, u.resetRequestedAt = null "
            + "where u.resetTokenExpiresAt is not null and u.resetTokenExpiresAt < :now")
    int clearExpiredResetTokens(@Param("now") Instant now);
}
