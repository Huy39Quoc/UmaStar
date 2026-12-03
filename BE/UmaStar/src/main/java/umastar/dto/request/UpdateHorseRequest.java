package umastar.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import umastar.enums.HorseSex;
import umastar.util.InputNormalizer;
import umastar.validation.ValidHorseBirthDate;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Yêu cầu cập nhật toàn bộ thông tin ngựa ({@code PUT /api/v1/horses/{id}}); các trường không bắt buộc để trống nghĩa là xóa giá trị cũ.
 * Số microchip gồm đúng 15 chữ số (chuẩn ISO 11784/11785), được cắt khoảng trắng đầu/cuối; ngày sinh không ở tương lai
 * và tuổi tối đa 40; cân nặng từ 100 đến 1000 kg.
 */
public record UpdateHorseRequest(

        @NotBlank(message = "Vui lòng nhập tên ngựa")
        @Size(max = 150, message = "Tên ngựa tối đa 150 ký tự")
        String name,

        @NotBlank(message = "Vui lòng nhập số microchip")
        @Pattern(regexp = "^[0-9]{15}$", message = "Số microchip phải gồm đúng 15 chữ số")
        String microchipNo,

        @Size(max = 50, message = "Số hộ chiếu tối đa 50 ký tự")
        String passportNo,

        @Size(max = 100, message = "Giống ngựa tối đa 100 ký tự")
        String breed,

        HorseSex sex,

        @ValidHorseBirthDate
        LocalDate birthDate,

        @Size(max = 50, message = "Màu lông tối đa 50 ký tự")
        String color,

        @DecimalMin(value = "100.00", message = "Cân nặng tối thiểu 100 kg")
        @DecimalMax(value = "1000.00", message = "Cân nặng tối đa 1000 kg")
        @Digits(integer = 4, fraction = 2, message = "Cân nặng tối đa 2 chữ số thập phân")
        BigDecimal weightKg,

        @Size(max = 2000, message = "Ghi chú sức khỏe tối đa 2000 ký tự")
        String healthNotes) {

    public UpdateHorseRequest {
        name = InputNormalizer.trim(name);
        microchipNo = InputNormalizer.trim(microchipNo);
        passportNo = InputNormalizer.blankToNull(passportNo);
        breed = InputNormalizer.blankToNull(breed);
        color = InputNormalizer.blankToNull(color);
        healthNotes = InputNormalizer.blankToNull(healthNotes);
    }
}
