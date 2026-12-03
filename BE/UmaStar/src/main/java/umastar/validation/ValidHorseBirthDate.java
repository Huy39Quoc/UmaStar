package umastar.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Kiểm tra ngày sinh của ngựa: không ở tương lai và tuổi tối đa {@value ValidHorseBirthDateValidator#MAX_AGE_YEARS} năm.
 * Giá trị {@code null} được coi là hợp lệ (ngày sinh không bắt buộc).
 */
@Documented
@Constraint(validatedBy = ValidHorseBirthDateValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidHorseBirthDate {

    String message() default "Ngày sinh của ngựa không hợp lệ";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
