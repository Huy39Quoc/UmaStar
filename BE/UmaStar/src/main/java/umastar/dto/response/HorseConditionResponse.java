package umastar.dto.response;

import umastar.enums.HorseCondition;
import umastar.enums.HorseConditionStage;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Một bản nhật ký sức khỏe của một con ngựa trên chuyến, kèm người ghi và ảnh minh chứng. */
public record HorseConditionResponse(
        UUID id,
        UUID tripId,
        UUID horseId,
        String horseName,
        String microchipNo,
        HorseConditionStage stage,
        HorseCondition condition,
        String note,
        List<String> photoUrls,
        UUID recordedById,
        String recordedByName,
        Instant recordedAt) {
}
