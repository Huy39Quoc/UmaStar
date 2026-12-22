package umastar.config;

import org.junit.jupiter.api.Test;

import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JobPropertiesTest {

    @Test
    void hasSensibleDefaults() {
        JobProperties p = new JobProperties();

        assertTrue(p.isEnabled());
        assertEquals("0 0 3 * * *", p.cleanupCronOrDefault());
        assertEquals("0 30 3 * * *", p.autoconfirmCronOrDefault());
        assertEquals("0 0 8 * * *", p.reminderCronOrDefault());
        assertEquals(600_000L, p.getTripMonitorIntervalMs());
        assertEquals(60_000L, p.getTripMonitorInitialDelayMs());
        assertEquals(ZoneId.of("Asia/Ho_Chi_Minh"), p.zoneId());
    }

    @Test
    void blankCronOrZoneFallsBackToDefaultInsteadOfBreakingTheSchedule() {
        JobProperties p = new JobProperties();
        // JOBS_*_CRON= để trống trong .env cho ra chuỗi rỗng chứ không phải "không có giá trị"
        p.setCleanupCron("");
        p.setAutoconfirmCron("   ");
        p.setReminderCron(null);
        p.setZone("");

        assertEquals("0 0 3 * * *", p.cleanupCronOrDefault());
        assertEquals("0 30 3 * * *", p.autoconfirmCronOrDefault());
        assertEquals("0 0 8 * * *", p.reminderCronOrDefault());
        assertEquals(ZoneId.of("Asia/Ho_Chi_Minh"), p.zoneId());
    }

    @Test
    void usesConfiguredValuesAndTrimsCron() {
        JobProperties p = new JobProperties();
        p.setCleanupCron("  0 15 2 * * *  ");
        p.setZone("UTC");

        assertEquals("0 15 2 * * *", p.cleanupCronOrDefault());
        assertEquals(ZoneId.of("UTC"), p.zoneId());
        assertTrue(p.isZoneValid());
    }

    @Test
    void rejectsUnknownZone() {
        JobProperties p = new JobProperties();
        p.setZone("Mars/Olympus_Mons");

        assertFalse(p.isZoneValid());
    }
}
