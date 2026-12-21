package umastar.dto.request;

import jakarta.validation.constraints.Size;
import umastar.util.InputNormalizer;

/** Quyết định về yêu cầu đổi lộ trình. Duyệt: ghi chú tùy chọn; từ chối ({@code /reject}): {@code decisionNote} bắt buộc. */
public record DecideRouteChangeRequest(

        @Size(max = 1000, message = "Ghi chú quyết định tối đa 1000 ký tự")
        String decisionNote) {

    public DecideRouteChangeRequest {
        decisionNote = InputNormalizer.blankToNull(decisionNote);
    }
}
