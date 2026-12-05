package umastar.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.ZoneOffset;

/** Sinh mã đơn vận chuyển ngắn gọn, dễ đọc theo ngày UTC (VD: {@code ORD-20261205-A9K3M2}). */
@Component
public class OrderCodeGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd")
            .withZone(ZoneOffset.UTC);
    private static final char[] ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final int SUFFIX_LENGTH = 6;

    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    public OrderCodeGenerator() {
        this(Clock.systemUTC());
    }

    OrderCodeGenerator(Clock clock) {
        this.clock = clock;
    }

    public String next() {
        StringBuilder sb = new StringBuilder(20);
        sb.append("ORD-").append(DATE_FORMAT.format(clock.instant())).append('-');
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }
}

