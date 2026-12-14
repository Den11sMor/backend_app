package com.mastermartini.backend.shared;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;
@Target({ElementType.FIELD,ElementType.PARAMETER,ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy=ClaveValidaValidator.class)
public @interface ClaveValida {
 String message() default "Usa al menos 8 caracteres con letras y números; si es muy larga, usa una contraseña más corta";
 Class<?>[] groups() default {};
 Class<? extends Payload>[] payload() default {};
}
