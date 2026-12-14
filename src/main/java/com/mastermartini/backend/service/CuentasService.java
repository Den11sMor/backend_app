package com.mastermartini.backend.service;
import com.mastermartini.backend.entity.*;
import com.mastermartini.backend.repository.UsuarioRepository;
import com.mastermartini.backend.exception.CredencialesInvalidasException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;

@Service
public class CuentasService {
 private final UsuarioRepository usuarios; private final PasswordEncoder encoder;
 public CuentasService(UsuarioRepository usuarios,PasswordEncoder encoder) {this.usuarios=usuarios;this.encoder=encoder;}
 public Usuario actual(String correo) { return usuarios.findByCorreo(correo).orElseThrow(()->new CredencialesInvalidasException("Sesión inválida")); }
 @Transactional public Usuario editarPerfil(String correo,String nombre,String telefono) {
  var u=actual(correo);u.setNombre(nombre.trim());u.setTelefono(telefono.trim());return usuarios.save(u);
 }
 @Transactional public String generarCodigo(String correo,String clave) {
  var u=usuarios.bloquearPorCorreo(correo).orElseThrow(()->new CredencialesInvalidasException("Credenciales incorrectas"));
  if(!encoder.matches(clave,u.getPasswordHash())) throw new CredencialesInvalidasException("Credenciales incorrectas");
  byte[] bytes=new byte[24];new SecureRandom().nextBytes(bytes);
  String codigo=HexFormat.of().formatHex(bytes);
  u.setRecuperacionHash(hash(codigo));u.setIntentosRecuperacion(0);u.setBloqueoRecuperacion(null);usuarios.save(u);
  return codigo; // Solo se muestra una vez; en MySQL se conserva únicamente su hash.
 }
 // El bloqueo de fila impide reutilizar el código en dos solicitudes simultáneas.
 @Transactional public boolean recuperar(String correo,String codigo,String nueva) {
  var encontrado=usuarios.bloquearPorCorreo(correo.trim().toLowerCase(java.util.Locale.ROOT));
  String recibido=hash(codigo); if(encontrado.isEmpty()) return false;
  var u=encontrado.get(); Instant ahora=Instant.now();
  if(!Boolean.TRUE.equals(u.getActivo()) || (u.getBloqueoRecuperacion()!=null && u.getBloqueoRecuperacion().isAfter(ahora))) return false;
  boolean coincide=u.getRecuperacionHash()!=null && MessageDigest.isEqual(recibido.getBytes(StandardCharsets.UTF_8),u.getRecuperacionHash().getBytes(StandardCharsets.UTF_8));
  if(!coincide) {
   int intentos=u.getIntentosRecuperacion()+1;u.setIntentosRecuperacion(intentos);
   if(intentos>=5){u.setBloqueoRecuperacion(ahora.plusSeconds(900));u.setIntentosRecuperacion(0);}
   usuarios.save(u);return false;
  }
  u.setPasswordHash(encoder.encode(nueva));u.setRecuperacionHash(null);
  u.setVersionSesion(u.getVersionSesion()+1);u.setIntentosRecuperacion(0);u.setBloqueoRecuperacion(null);usuarios.save(u);return true;
 }
 @Transactional public Usuario cambiarRol(long id,Rol rol) {
  var administradores=usuarios.bloquearAdministradores(Rol.ADMINISTRADOR);
  var u=usuarios.findById(id).orElseThrow(()->new IllegalArgumentException("Usuario no encontrado"));
  if(u.getRol()==Rol.ADMINISTRADOR && rol!=Rol.ADMINISTRADOR && administradores.size()<=1) throw new IllegalArgumentException("Debe permanecer al menos un administrador activo");
  u.setRol(rol);u.setVersionSesion(u.getVersionSesion()+1);return usuarios.save(u);
 }
 static String hash(String codigo) {
  try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(codigo.replace(" ","").replace("-","").toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.UTF_8)));}
  catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
 }
}
