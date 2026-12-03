package umastar.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Bộ kiểm tra ngày sinh ngựa cho {@link ValidHorseBirthDate}; tính theo ngày UTC như mọi thời điểm khác của hệ thống. */
public class ValidHorseBirthDateValidator implements ConstraintValidator<ValidHorseBirthDate, LocalDate> {

    public static final int MAX_AGE_YEARS = 40;

    private final Clock clock;

    public ValidHorseBirthDateValidator() {
        this(Clock.systemUTC());
    }

    ValidHorseBirthDateValidator(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        if (value.isAfter(today)) {
            return reject(context, "Ngày sinh của ngựa không được ở tương lai");
        }
        if (value.isBefore(today.minusYears(MAX_AGE_YEARS))) {
            return reject(context, "Tuổi của ngựa tối đa " + MAX_AGE_YEARS + " năm");
        }
        return true;
    }

    private static boolean reject(ConstraintValidatorContext context, String message) {
        if (context != null) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        }
        return false;
    }
}
