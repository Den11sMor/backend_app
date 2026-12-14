package com.mastermartini.backend.config;
import com.mastermartini.backend.entity.*;
import com.mastermartini.backend.repository.UsuarioRepository;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AutenticacionActualTest {
 private Jwt jwt(Long version){var b=Jwt.withTokenValue("token").header("alg","HS256").subject("alumno@test.cl").claim("roles",List.of("ADMINISTRADOR"));if(version!=null)b.claim("version",version);return b.build();}
 @Test void ignoraRolesDelTokenYUsaLaBase(){var r=mock(UsuarioRepository.class);var u=new Usuario();u.setRol(Rol.ESTUDIANTE);when(r.findByCorreo("alumno@test.cl")).thenReturn(Optional.of(u));var a=new AutenticacionActual(r).convert(jwt(0L));assertEquals("alumno@test.cl",a.getName());assertEquals("ROLE_ESTUDIANTE",a.getAuthorities().iterator().next().getAuthority());assertNotNull(new AutenticacionActual(r).convert(jwt(null)));}
 @Test void rechazaCuentaAusenteInactivaYVersionAntigua(){var r=mock(UsuarioRepository.class);when(r.findByCorreo(anyString())).thenReturn(Optional.empty());var c=new AutenticacionActual(r);assertThrows(OAuth2AuthenticationException.class,()->c.convert(jwt(0L)));var u=new Usuario();u.setActivo(false);when(r.findByCorreo(anyString())).thenReturn(Optional.of(u));assertThrows(OAuth2AuthenticationException.class,()->c.convert(jwt(0L)));u.setActivo(true);u.setVersionSesion(1);assertThrows(OAuth2AuthenticationException.class,()->c.convert(jwt(0L)));assertNotNull(c.convert(jwt(1L)));}
}
