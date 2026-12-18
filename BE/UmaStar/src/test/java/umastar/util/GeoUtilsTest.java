package umastar.util;

import org.junit.jupiter.api.Test;
import umastar.util.GeoUtils.Point;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeoUtilsTest {

    @Test
    void computesGreatCircleAndPolylineDistancesAccurately() {
        // ~111.195 km per 1 degree latitude
        double oneDegLat = GeoUtils.distanceMeters(0.0, 0.0, 1.0, 0.0);
        assertEquals(111_195.0, oneDegLat, 200.0);

        // Antimeridian crossing (179.9° -> -179.9° is ~0.2° ~ 22.2 km at equator)
        double cross180 = GeoUtils.distanceMeters(0.0, 179.9, 0.0, -179.9);
        assertEquals(22_239.0, cross180, 200.0);

        // Distance to polyline < 2 points -> NaN
        assertTrue(Double.isNaN(GeoUtils.distanceToPolylineMeters(new Point(0, 0), List.of(new Point(0, 0)))));

        // Distance to segment from midpoint north of equator segment (0,0)->(0,1)
        double offsetNorth = GeoUtils.distanceToPolylineMeters(
                new Point(0.5, 0.5),
                List.of(new Point(0.0, 0.0), new Point(0.0, 1.0)));
        assertEquals(55_597.0, offsetNorth, 500.0);
    }
}

