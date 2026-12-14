package com.mastermartini.backend.shared;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;
public class ClaveValidaValidator implements ConstraintValidator<ClaveValida,String> {
 @Override public boolean isValid(String valor,ConstraintValidatorContext contexto) {
  return valor!=null && valor.length()>=8 && valor.getBytes(StandardCharsets.UTF_8).length<=72
   && valor.codePoints().anyMatch(Character::isLetter) && valor.codePoints().anyMatch(Character::isDigit);
 }
}
