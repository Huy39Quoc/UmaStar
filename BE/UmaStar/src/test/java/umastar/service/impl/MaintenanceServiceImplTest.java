package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.config.JobProperties;
import umastar.repository.RefreshTokenRepository;
import umastar.repository.UserRepository;
import umastar.service.MaintenanceService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-20T03:00:00Z");

    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private UserRepository userRepository;

    @Test
    void cleanupDeletesExpiredAndOldRevokedTokensAndClearsExpiredResetTokens() {
        JobProperties props = new JobProperties();
        props.setRevokedTokenRetentionDays(30);
        Instant revokedCutoff = Instant.parse("2026-11-20T03:00:00Z");

        when(refreshTokenRepository.deleteExpiredBefore(NOW)).thenReturn(4);
        when(refreshTokenRepository.deleteRevokedBefore(revokedCutoff)).thenReturn(2);
        when(userRepository.clearExpiredResetTokens(NOW)).thenReturn(3);

        MaintenanceService.CleanupResult result = new MaintenanceServiceImpl(
                refreshTokenRepository, userRepository, props, Clock.fixed(NOW, ZoneOffset.UTC))
                .cleanupExpiredCredentials();

        assertEquals(6, result.refreshTokensDeleted());
        assertEquals(3, result.resetTokensCleared());
    }
}

