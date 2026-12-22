package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.service.HandoverAutoConfirmService;
import umastar.service.MaintenanceService;
import umastar.service.ReminderService;
import umastar.service.TripMonitorService;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduledJobsTest {

    @Mock
    private MaintenanceService maintenanceService;
    @Mock
    private ReminderService reminderService;
    @Mock
    private TripMonitorService tripMonitorService;
    @Mock
    private HandoverAutoConfirmService autoConfirmService;

    private ScheduledJobs jobs() {
        return new ScheduledJobs(maintenanceService, reminderService, tripMonitorService, autoConfirmService);
    }

    @Test
    void eachJobDelegatesToItsService() {
        when(maintenanceService.cleanupExpiredCredentials()).thenReturn(new MaintenanceService.CleanupResult(1, 2));
        when(autoConfirmService.autoConfirmOverdue()).thenReturn(3);
        when(reminderService.remindExpiringDocuments()).thenReturn(1);
        when(reminderService.remindMissingDocuments()).thenReturn(2);
        when(reminderService.remindPendingOrders()).thenReturn(3);
        when(tripMonitorService.checkRunningTrips()).thenReturn(new TripMonitorService.TripMonitorResult(1, 1));

        jobs().cleanupExpiredCredentials();
        jobs().autoConfirmHandovers();
        jobs().sendReminders();
        jobs().monitorRunningTrips();

        verify(maintenanceService).cleanupExpiredCredentials();
        verify(autoConfirmService).autoConfirmOverdue();
        verify(reminderService).remindExpiringDocuments();
        verify(reminderService).remindMissingDocuments();
        verify(reminderService).remindPendingOrders();
        verify(tripMonitorService).checkRunningTrips();
    }

    @Test
    void aFailingJobNeverPropagatesAndDoesNotStopTheOtherReminders() {
        when(maintenanceService.cleanupExpiredCredentials()).thenThrow(new IllegalStateException("db down"));
        when(autoConfirmService.autoConfirmOverdue()).thenThrow(new IllegalStateException("db down"));
        when(tripMonitorService.checkRunningTrips()).thenThrow(new IllegalStateException("db down"));
        when(reminderService.remindExpiringDocuments()).thenThrow(new IllegalStateException("db down"));
        when(reminderService.remindMissingDocuments()).thenReturn(0);
        when(reminderService.remindPendingOrders()).thenReturn(0);

        assertDoesNotThrow(() -> jobs().cleanupExpiredCredentials());
        assertDoesNotThrow(() -> jobs().autoConfirmHandovers());
        assertDoesNotThrow(() -> jobs().monitorRunningTrips());
        assertDoesNotThrow(() -> jobs().sendReminders());

        // Việc nhắc đầu tiên lỗi nhưng hai việc nhắc còn lại vẫn chạy
        verify(reminderService).remindMissingDocuments();
        verify(reminderService).remindPendingOrders();
    }
}
