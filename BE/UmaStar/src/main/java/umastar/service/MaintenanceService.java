package umastar.service;

/** Dọn dẹp dữ liệu xác thực quá hạn (tác vụ chạy nền, Flow 7). */
public interface MaintenanceService {

    /**
     * Xóa refresh token đã hết hạn và token đã bị thu hồi quá thời gian lưu ({@code app.jobs.revoked-token-retention-days});
     * token chưa hết hạn mới bị thu hồi được giữ lại để còn phát hiện việc dùng lại token cũ. Đồng thời xóa mã đặt lại mật khẩu
     * ({@code resetToken*}) đã quá hạn khỏi người dùng. Chạy trong một giao dịch.
     */
    CleanupResult cleanupExpiredCredentials();

    /** Số refresh token đã xóa và số tài khoản đã dọn mã đặt lại mật khẩu quá hạn. */
    record CleanupResult(int refreshTokensDeleted, int resetTokensCleared) {
    }
}
