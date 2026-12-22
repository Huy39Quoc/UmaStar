package umastar.service;

import java.time.LocalDate;

/**
 * Xuất báo cáo quản lý ra tệp CSV để tải về (Flow 7). Nội dung lấy từ {@link ReportService} nên dùng chung ràng buộc khoảng ngày,
 * cách tính và quyền truy cập với các API báo cáo dạng JSON. CSV có BOM UTF-8 và mở trực tiếp được bằng Excel; ở máy dùng dấu phân cách
 * danh sách là dấu chấm phẩy (vd. Excel tiếng Việt) hãy dùng Data &gt; From Text/CSV để nhập.
 */
public interface ReportExportService {

    /** Tệp tải về: tên tệp (chỉ ASCII), loại nội dung và dữ liệu. */
    record ExportedFile(String filename, String contentType, byte[] content) {
    }

    /** Doanh thu theo nhóm và tổng theo loại tiền; tham số như {@link ReportService#getRevenue}. */
    ExportedFile exportRevenue(LocalDate from, LocalDate to, String groupBy);

    /** Chi phí theo loại tiền và danh sách đơn vượt giá báo (hai bảng cách nhau một dòng trống). */
    ExportedFile exportCosts(LocalDate from, LocalDate to);

    /** Tỷ lệ giao đúng hạn: một dòng tổng và một dòng cho mỗi loại vận chuyển. */
    ExportedFile exportOnTimeDelivery(LocalDate from, LocalDate to);

    /** Tổng quan hiện tại dạng bảng hai cột (chỉ số, giá trị). */
    ExportedFile exportSummary();
}
