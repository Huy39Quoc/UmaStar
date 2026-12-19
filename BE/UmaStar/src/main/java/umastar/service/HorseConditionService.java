package umastar.service;

import umastar.dto.request.CreateHorseConditionRequest;
import umastar.dto.response.HorseConditionResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.HorseConditionStage;
import umastar.enums.Role;

import java.util.UUID;

/** Nhật ký sức khỏe ngựa trong suốt chuyến (Flow 4): Tài xế / Escort ghi, các bên liên quan xem. */
public interface HorseConditionService {

    /**
     * Ghi nhật ký sức khỏe cho một con ngựa. Người ghi phải là Tài xế / Escort được phân công trên chuyến
     * (TRIP_NOT_ASSIGNED_STAFF nếu không). Ngựa phải thuộc đơn của chuyến (TRIP_HORSE_NOT_IN_ORDER).
     *
     * <p>Giai đoạn phải khớp trạng thái chuyến (HORSE_CONDITION_STAGE_INVALID): {@code PRE_DEPARTURE} khi chuyến PLANNED hoặc
     * DEPARTED; {@code IN_TRANSIT} và {@code ON_ARRIVAL} khi chuyến DEPARTED hoặc IN_TRANSIT. Tình trạng NOT_EATING / STRESSED /
     * CLIMATE_CHANGE bắt buộc có ghi chú; tối đa 5 ảnh, mỗi ảnh phải do API upload ảnh của hệ thống sinh ra (HORSE_CONDITION_INVALID).
     *
     * <p>Tình trạng khác STABLE: thông báo cho Coordinator phụ trách đơn và các Manager đang hoạt động.
     */
    HorseConditionResponse recordCondition(UUID userId, UUID tripId, CreateHorseConditionRequest request);

    /**
     * Xem nhật ký sức khỏe ngựa của chuyến, mới nhất trước, lọc tùy chọn theo ngựa và giai đoạn. Quyền xem: Customer chủ đơn
     * (khác trả TRIP_NOT_FOUND), Manager và Specialist, Coordinator phụ trách đơn (TRIP_NOT_ASSIGNED_COORDINATOR),
     * Tài xế / Escort được phân công (TRIP_NOT_ASSIGNED_STAFF).
     */
    PageResponse<HorseConditionResponse> listConditions(UUID userId, Role role, UUID tripId, UUID horseId,
                                                        HorseConditionStage stage, Integer page, Integer size, String sort);
}
