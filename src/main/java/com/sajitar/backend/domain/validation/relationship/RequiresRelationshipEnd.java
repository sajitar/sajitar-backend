package com.sajitar.backend.domain.validation.relationship;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.UUID;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = RequiresRelationshipEnd.Validator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresRelationshipEnd {

    String message() default "{validation.not-null}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    interface Ends {

        UUID originId();

        UUID targetId();

    }

    class Validator implements ConstraintValidator<RequiresRelationshipEnd, Ends> {

        @Override
        public boolean isValid(final Ends value, final ConstraintValidatorContext context) {
            if (value == null) {
                return true;
            }
            if (value.originId() != null || value.targetId() != null) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate("{validation.not-null}")
                    .addPropertyNode("originId")
                    .addConstraintViolation();
            context.buildConstraintViolationWithTemplate("{validation.not-null}")
                    .addPropertyNode("targetId")
                    .addConstraintViolation();
            return false;
        }

    }

}
