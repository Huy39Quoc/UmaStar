package umastar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Thông tin từng con ngựa trong yêu cầu đặt đơn vận chuyển (kèm 1–5 ảnh minh chứng đã tải lên). */
public record CreateOrderHorseRequest(

        @NotNull(message = "Vui lòng chọn ngựa")
        UUID horseId,

        @Size(max = 2000, message = "Ghi chú tình trạng trước vận chuyển tối đa 2000 ký tự")
        String preTransportNote,

        @Size(max = 2000, message = "Ghi chú chăm sóc đặc biệt tối đa 2000 ký tự")
        String specialNote,

        @NotEmpty(message = "Mỗi con ngựa cần ít nhất 1 ảnh minh chứng trước vận chuyển")
        @Size(max = 5, message = "Mỗi con ngựa tối đa 5 ảnh minh chứng")
        List<@NotBlank(message = "URL ảnh minh chứng không được để trống")
                @Size(max = 500, message = "URL ảnh minh chứng tối đa 500 ký tự") String> preTransportPhotoUrls) {

    public CreateOrderHorseRequest {
        preTransportNote = InputNormalizer.blankToNull(preTransportNote);
        specialNote = InputNormalizer.blankToNull(specialNote);
        if (preTransportPhotoUrls != null) {
            List<String> normalized = new ArrayList<>(preTransportPhotoUrls.size());
            for (String url : preTransportPhotoUrls) {
                normalized.add(InputNormalizer.trim(url));
            }
            preTransportPhotoUrls = Collections.unmodifiableList(normalized);
        }
    }
}

