package umastar.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.config.JobProperties;
import umastar.repository.RefreshTokenRepository;
import umastar.repository.UserRepository;
import umastar.service.MaintenanceService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class MaintenanceServiceImpl implements MaintenanceService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JobProperties properties;
    private final Clock clock;

    @Autowired
    public MaintenanceServiceImpl(RefreshTokenRepository refreshTokenRepository, UserRepository userRepository, JobProperties properties) {
        this(refreshTokenRepository, userRepository, properties, Clock.systemUTC());
    }

    MaintenanceServiceImpl(RefreshTokenRepository refreshTokenRepository, UserRepository userRepository,
                           JobProperties properties, Clock clock) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public CleanupResult cleanupExpiredCredentials() {
        Instant now = clock.instant();
        int expired = refreshTokenRepository.deleteExpiredBefore(now);
        int revoked = refreshTokenRepository.deleteRevokedBefore(now.minus(Duration.ofDays(properties.getRevokedTokenRetentionDays())));
        int resetTokens = userRepository.clearExpiredResetTokens(now);
        return new CleanupResult(expired + revoked, resetTokens);
    }
}
