package umastar.dto.response;

import umastar.enums.HorseSex;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Thông tin ngựa trả ra cho API; kèm chủ sở hữu ({@code customerId}, {@code ownerName}) để nhân viên biết ngựa của ai. */
public record HorseResponse(
        UUID id,
        UUID customerId,
        String ownerName,
        String name,
        String microchipNo,
        String passportNo,
        String breed,
        HorseSex sex,
        LocalDate birthDate,
        String color,
        BigDecimal weightKg,
        String healthNotes,
        Instant createdAt,
        Instant updatedAt) {
}
