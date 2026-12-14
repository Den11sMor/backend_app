package com.mastermartini.backend.config;
import com.mastermartini.backend.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.core.*;

// Consulta el rol actual: cambiar permisos o recuperar la contraseña invalida sesiones antiguas.
@Component
public class AutenticacionActual implements Converter<Jwt, AbstractAuthenticationToken> {
 private final UsuarioRepository usuarios;
 public AutenticacionActual(UsuarioRepository usuarios) { this.usuarios=usuarios; }
 public AbstractAuthenticationToken convert(Jwt jwt) {
  var usuario=usuarios.findByCorreo(jwt.getSubject()).orElseThrow(AutenticacionActual::invalida);
  Number version=jwt.getClaim("version");
  if(!Boolean.TRUE.equals(usuario.getActivo()) || (version==null?0:version.longValue())!=usuario.getVersionSesion()) throw invalida();
  return new JwtAuthenticationToken(jwt,List.of(new SimpleGrantedAuthority("ROLE_"+usuario.getRol().name())),jwt.getSubject());
 }
 private static OAuth2AuthenticationException invalida() { return new OAuth2AuthenticationException(new OAuth2Error("invalid_token"),"Sesión inválida. Inicia sesión nuevamente."); }
}
