package com.mastermartini.backend.shared;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ClaveValidaTest {
 @Test void validaLimitesYUnicodeSinTruncarBCrypt(){var v=new ClaveValidaValidator();assertTrue(v.isValid("Martini2026",null));assertTrue(v.isValid("Árbol123",null));assertTrue(v.isValid("a".repeat(71)+"1",null));for(String s:new String[]{"","a1","12345678","abcdefgh","a".repeat(72)+"1","á".repeat(36)+"1"})assertFalse(v.isValid(s,null));assertFalse(v.isValid(null,null));}
}
