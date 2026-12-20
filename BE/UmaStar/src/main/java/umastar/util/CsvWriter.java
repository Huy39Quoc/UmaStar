package umastar.util;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

/**
 * Ghi CSV theo RFC 4180 để người dùng tải về và mở bằng Excel: dấu phẩy ngăn cột, mỗi dòng kết thúc bằng CRLF, có BOM UTF-8 ở đầu để
 * Excel hiển thị đúng tiếng Việt. Ô văn bản bắt đầu bằng {@code = + - @} hoặc ký tự điều khiển được thêm dấu {@code '} phía trước để
 * không bị Excel hiểu là công thức (CSV injection, vì tên khách hàng, mã đơn... do người dùng nhập); số ({@link Number}) không bị đổi.
 */
public final class CsvWriter {

    private static final String BOM = "\uFEFF";
    private static final String EOL = "\r\n";

    private final StringBuilder out = new StringBuilder(BOM);

    /** Thêm một dòng; {@code null} là ô trống, {@code BigDecimal} ghi dạng số thường (không dùng ký hiệu khoa học). */
    public CsvWriter row(Object... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(format(cells[i]));
        }
        out.append(EOL);
        return this;
    }

    /** Thêm một dòng trống để ngăn hai bảng trong cùng một tệp. */
    public CsvWriter blankLine() {
        out.append(EOL);
        return this;
    }

    public byte[] toBytes() {
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    static String format(Object cell) {
        if (cell == null) {
            return "";
        }
        if (cell instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }
        if (cell instanceof Number) {
            return cell.toString();
        }
        String text = cell.toString();
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        if (text.indexOf(',') >= 0 || text.indexOf('"') >= 0 || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0) {
            return '"' + text.replace("\"", "\"\"") + '"';
        }
        return text;
    }
}
