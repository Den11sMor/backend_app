package com.mastermartini.backend.config;
import com.mastermartini.backend.entity.*;
import com.mastermartini.backend.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Aprovisiona la cuenta inicial solo con configuración privada, nunca desde el registro público.
@Component
public class AdministradorInicial implements CommandLineRunner {
 private final UsuarioRepository usuarios;private final PasswordEncoder encoder;
 private final String correo,clave;
 public AdministradorInicial(UsuarioRepository usuarios,PasswordEncoder encoder,
  @Value("${app.admin.correo:}") String correo,@Value("${app.admin.password:}") String clave){this.usuarios=usuarios;this.encoder=encoder;this.correo=correo;this.clave=clave;}
 public void run(String... args) {
  if(correo.isBlank() && clave.isBlank())return;
  if(correo.isBlank()||clave.length()<12)throw new IllegalArgumentException("Configura una cuenta inicial y una clave privada de al menos 12 caracteres");
  String email=correo.trim().toLowerCase(java.util.Locale.ROOT);
  if(usuarios.findByCorreo(email).isPresent())return;
  var u=new Usuario("Administrador Equipo",email,"912345678",encoder.encode(clave));u.setRol(Rol.ADMINISTRADOR);usuarios.save(u);
 }
}
