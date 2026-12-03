package umastar.validation;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ValidHorseBirthDateValidatorTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC);

    private final ValidHorseBirthDateValidator validator = new ValidHorseBirthDateValidator(FIXED_CLOCK);

    @Test
    void acceptsNullTodayAndExactMaxAgeBoundary() {
        assertTrue(validator.isValid(null, null));
        assertTrue(validator.isValid(LocalDate.of(2026, 12, 3), null));
        assertTrue(validator.isValid(LocalDate.of(2020, 5, 10), null));
        assertTrue(validator.isValid(LocalDate.of(1986, 12, 3), null));
    }

    @Test
    void rejectsFutureAndOverMaxAgeDatesWithSpecificMessages() {
        assertRejectedWithMessage(LocalDate.of(2026, 12, 4), "Ngày sinh của ngựa không được ở tương lai");
        assertRejectedWithMessage(LocalDate.of(1986, 12, 2),
                "Tuổi của ngựa tối đa " + ValidHorseBirthDateValidator.MAX_AGE_YEARS + " năm");
    }

    private void assertRejectedWithMessage(LocalDate date, String expectedMessage) {
        ConstraintValidatorContext context = mock(ConstraintValidatorContext.class);
        ConstraintValidatorContext.ConstraintViolationBuilder builder =
                mock(ConstraintValidatorContext.ConstraintViolationBuilder.class);
        when(context.buildConstraintViolationWithTemplate(expectedMessage)).thenReturn(builder);

        assertFalse(validator.isValid(date, context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(expectedMessage);
        verify(builder).addConstraintViolation();
    }
}

