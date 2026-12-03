package umastar.service;

import umastar.dto.request.CreateHorseRequest;
import umastar.dto.request.UpdateHorseRequest;
import umastar.dto.response.HorseResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.HorseSex;
import umastar.enums.Role;

import java.util.UUID;

/**
 * Nghiệp vụ quản lý ngựa đua. Khách hàng chỉ thấy và thao tác trên ngựa của mình; Logistics Manager và
 * Transport Specialist được xem toàn bộ (chỉ đọc). Quyền theo role do controller kiểm tra, service lo phạm vi dữ liệu.
 */
public interface HorseService {

    /**
     * Tìm kiếm / phân trang ngựa theo từ khóa (tên, số microchip, số hộ chiếu, giống) và giới tính.
     * Khách hàng luôn bị giới hạn trong ngựa của mình (bỏ qua {@code customerId}); nhân viên có thể lọc theo {@code customerId}.
     */
    PageResponse<HorseResponse> searchHorses(UUID userId, Role role, String keyword, HorseSex sex, UUID customerId,
                                             Integer page, Integer size, String sort);

    /** Xem chi tiết ngựa; khách hàng xem ngựa của người khác sẽ nhận HORSE_NOT_FOUND. */
    HorseResponse getHorse(UUID userId, Role role, UUID horseId);

    /** Đăng ký ngựa mới cho khách hàng đang đăng nhập; số microchip không được trùng trong toàn hệ thống. */
    HorseResponse createHorse(UUID userId, CreateHorseRequest request);

    /** Cập nhật toàn bộ thông tin ngựa của chính khách hàng đang đăng nhập. */
    HorseResponse updateHorse(UUID userId, UUID horseId, UpdateHorseRequest request);

    /**
     * Xóa ngựa của chính khách hàng đang đăng nhập (xóa thật). Không xóa được khi ngựa nằm trong đơn chưa kết thúc
     * (HORSE_IN_ACTIVE_ORDER) hoặc đã từng nằm trong đơn nào (RESOURCE_IN_USE, vì còn lịch sử vận chuyển).
     */
    void deleteHorse(UUID userId, UUID horseId);
}
