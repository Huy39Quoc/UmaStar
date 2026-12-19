package umastar.dto.response;

import java.util.List;
import java.util.UUID;

/** Chi tiết một con ngựa trong đơn vận chuyển (gồm ghi chú và danh sách ảnh minh chứng trước vận chuyển). */
public record OrderHorseResponse(
        UUID horseId,
        String horseName,
        String microchipNo,
        String stallNumber,
        String specialNote,
        String preTransportNote,
        List<String> preTransportPhotoUrls) {
}

