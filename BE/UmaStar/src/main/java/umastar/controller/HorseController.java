package umastar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import umastar.dto.request.CreateHorseRequest;
import umastar.dto.request.UpdateHorseRequest;
import umastar.dto.response.HorseResponse;
import umastar.dto.response.PageResponse;
import umastar.enums.HorseSex;
import umastar.security.SecurityUtils;
import umastar.service.HorseService;

import java.util.UUID;

/** API quản lý ngựa đua: khách hàng CRUD ngựa của mình; Logistics Manager và Transport Specialist chỉ xem. */
@RestController
@RequestMapping("/api/v1/horses")
@PreAuthorize("hasAnyRole('CUSTOMER', 'LOGISTICS_MANAGER', 'TRANSPORT_SPECIALIST')")
@Tag(name = "Horses", description = "Quản lý ngựa đua — [CUSTOMER: ngựa của mình; LOGISTICS_MANAGER, TRANSPORT_SPECIALIST: chỉ xem]")
public class HorseController {

    private final HorseService horseService;

    public HorseController(HorseService horseService) {
        this.horseService = horseService;
    }

    /** Danh sách ngựa có lọc theo từ khóa (tên, microchip, hộ chiếu, giống), giới tính và phân trang. */
    @Operation(summary = "[CUSTOMER, LOGISTICS_MANAGER, TRANSPORT_SPECIALIST] Danh sách ngựa",
            description = "Quyền truy cập: CUSTOMER (chỉ ngựa của mình), LOGISTICS_MANAGER và TRANSPORT_SPECIALIST (toàn bộ, "
                    + "lọc thêm theo customerId). sort: name, birthDate, createdAt.")
    @GetMapping
    public PageResponse<HorseResponse> searchHorses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) HorseSex sex,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        return horseService.searchHorses(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(),
                keyword, sex, customerId, page, size, sort);
    }

    /** Xem chi tiết một con ngựa; khách hàng chỉ xem được ngựa của mình. */
    @Operation(summary = "[CUSTOMER, LOGISTICS_MANAGER, TRANSPORT_SPECIALIST] Chi tiết ngựa",
            description = "Quyền truy cập: CUSTOMER (chỉ ngựa của mình), LOGISTICS_MANAGER, TRANSPORT_SPECIALIST.")
    @GetMapping("/{id}")
    public HorseResponse getHorse(@PathVariable UUID id) {
        return horseService.getHorse(SecurityUtils.getCurrentUserId(), SecurityUtils.getCurrentRole(), id);
    }

    /** Đăng ký ngựa mới: số microchip 15 chữ số, không trùng; ngày sinh không ở tương lai và tuổi ≤ 40; cân nặng 100–1000 kg. */
    @Operation(summary = "[CUSTOMER] Đăng ký ngựa",
            description = "Quyền truy cập: Chỉ CUSTOMER. Ngựa thuộc về khách hàng đang đăng nhập.")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HorseResponse createHorse(@Valid @RequestBody CreateHorseRequest request) {
        return horseService.createHorse(SecurityUtils.getCurrentUserId(), request);
    }

    /** Cập nhật toàn bộ thông tin ngựa của mình. */
    @Operation(summary = "[CUSTOMER] Cập nhật ngựa",
            description = "Quyền truy cập: Chỉ CUSTOMER, chỉ sửa ngựa của mình (ngựa người khác trả 404).")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping("/{id}")
    public HorseResponse updateHorse(@PathVariable UUID id, @Valid @RequestBody UpdateHorseRequest request) {
        return horseService.updateHorse(SecurityUtils.getCurrentUserId(), id, request);
    }

    /** Xóa ngựa của mình (xóa thật); không xóa được khi ngựa đang nằm trong đơn chưa kết thúc hoặc đã có lịch sử đơn. */
    @Operation(summary = "[CUSTOMER] Xóa ngựa",
            description = "Quyền truy cập: Chỉ CUSTOMER, chỉ xóa ngựa của mình; không xóa được nếu ngựa đang trong đơn hoạt động.")
    @PreAuthorize("hasRole('CUSTOMER')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHorse(@PathVariable UUID id) {
        horseService.deleteHorse(SecurityUtils.getCurrentUserId(), id);
    }
}
