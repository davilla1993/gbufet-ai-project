package com.dgtcp.gbufet_backend.iam.validation;

import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Adresse email conforme à {@link InstitutionalEmailPolicy}. */
@NotBlank
@Email
@Pattern(regexp = InstitutionalEmailPolicy.REGEX, flags = Pattern.Flag.CASE_INSENSITIVE)
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Documented
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface InstitutionalEmail {

    String message() default ErrorMessages.EMAIL_DOMAIN_INVALID;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
