package umastar.util;

import java.util.List;

/**
 * Tính toán hình học trên bề mặt Trái Đất cho theo dõi GPS: khoảng cách giữa hai điểm và khoảng cách từ một điểm tới tuyến đường
 * (đường gấp khúc nối các điểm dừng). Toàn bộ khoảng cách tính bằng mét; tuyến được xấp xỉ bằng các đoạn thẳng trong mặt phẳng
 * cục bộ quanh điểm cần đo, đủ chính xác cho ngưỡng cảnh báo hàng chục km.
 */
public final class GeoUtils {

    private static final double EARTH_RADIUS_METERS = 6_371_008.8;

    /** Một điểm trên bản đồ (độ). */
    public record Point(double latitude, double longitude) {
    }

    private GeoUtils() {
    }

    /** Khoảng cách đường tròn lớn (haversine) giữa hai điểm. */
    public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = phi2 - phi1;
        double dLambda = Math.toRadians(normalizeLongitudeDelta(lng2 - lng1));
        double a = Math.sin(dPhi / 2) * Math.sin(dPhi / 2)
                + Math.cos(phi1) * Math.cos(phi2) * Math.sin(dLambda / 2) * Math.sin(dLambda / 2);
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    /** Khoảng cách từ điểm tới đoạn thẳng AB (điểm gần nhất có thể là một đầu mút). */
    public static double distanceToSegmentMeters(Point p, Point a, Point b) {
        double[] pa = project(p, a);
        double[] pb = project(p, b);
        double dx = pb[0] - pa[0];
        double dy = pb[1] - pa[1];
        double lengthSquared = dx * dx + dy * dy;
        // Gốc tọa độ là chính điểm p nên khoảng cách từ p tới đoạn là khoảng cách từ gốc tới đoạn.
        double t = lengthSquared == 0 ? 0 : Math.max(0, Math.min(1, -(pa[0] * dx + pa[1] * dy) / lengthSquared));
        double cx = pa[0] + t * dx;
        double cy = pa[1] + t * dy;
        return Math.hypot(cx, cy);
    }

    /**
     * Khoảng cách ngắn nhất từ điểm tới đường gấp khúc nối {@code route} theo thứ tự. Cần ít nhất 2 điểm; ít hơn thì trả
     * {@link Double#NaN} vì không xác định được tuyến.
     */
    public static double distanceToPolylineMeters(Point p, List<Point> route) {
        if (route.size() < 2) {
            return Double.NaN;
        }
        double best = Double.MAX_VALUE;
        for (int i = 0; i < route.size() - 1; i++) {
            best = Math.min(best, distanceToSegmentMeters(p, route.get(i), route.get(i + 1)));
        }
        return best;
    }

    /** Tọa độ phẳng (x: đông, y: bắc, mét) của {@code q} trong hệ có gốc tại {@code origin}. */
    private static double[] project(Point origin, Point q) {
        double dLng = normalizeLongitudeDelta(q.longitude() - origin.longitude());
        double x = Math.toRadians(dLng) * Math.cos(Math.toRadians(origin.latitude())) * EARTH_RADIUS_METERS;
        double y = Math.toRadians(q.latitude() - origin.latitude()) * EARTH_RADIUS_METERS;
        return new double[]{x, y};
    }

    /** Đưa chênh lệch kinh độ về [-180, 180] để đúng khi tuyến cắt kinh tuyến 180°. */
    private static double normalizeLongitudeDelta(double delta) {
        double d = delta % 360;
        if (d > 180) {
            d -= 360;
        } else if (d < -180) {
            d += 360;
        }
        return d;
    }
}
