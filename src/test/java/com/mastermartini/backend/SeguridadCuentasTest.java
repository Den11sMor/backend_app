package com.mastermartini.backend;

import com.mastermartini.backend.entity.*;
import com.mastermartini.backend.repository.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Prueba permisos y recuperación con JWT real. No sustituye la seguridad por botones ocultos.
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class SeguridadCuentasTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json;
 @Autowired UsuarioRepository usuarios; @Autowired UsuarioInteresRepository relaciones;
 @Autowired FavoritoRepository favoritos; @Autowired ContenidoRepository contenidos;
 @Autowired com.mastermartini.backend.cursos.CursoRepository cursos;
 @Autowired com.mastermartini.backend.recetas.RecetaRepository recetas;
 @Autowired com.mastermartini.backend.videos.VideoRepository videos;
 @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;
 @BeforeEach void limpiar() {
  favoritos.deleteAll();relaciones.deleteAll();cursos.deleteAll();recetas.deleteAll();videos.deleteAll();contenidos.deleteAll();usuarios.deleteAll();
 }
 Usuario cuenta(String correo,Rol rol) {
  var u=new Usuario("Usuario Prueba",correo,"912345678",encoder.encode("Martini2026"));u.setRol(rol);return usuarios.save(u);
 }
 String token(String correo) throws Exception {return token(correo,"Martini2026");}
 String token(String correo,String clave) throws Exception {
  var r=mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("correo",correo,"password",clave)))).andExpect(status().isOk()).andReturn();
  return json.readTree(r.getResponse().getContentAsString()).get("token").asText();
 }
 String codigo(String jwt) throws Exception {
  var r=mvc.perform(post("/api/usuarios/recuperacion-codigo").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"Martini2026\"}")).andExpect(status().isOk()).andReturn();
  return json.readTree(r.getResponse().getContentAsString()).get("codigo").asText();
 }
 org.springframework.test.web.servlet.ResultActions recuperar(String correo,String codigo,String clave) throws Exception {
  return mvc.perform(post("/api/usuarios/recuperar").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("correo",correo,"codigo",codigo,"password",clave))));
 }
 @ParameterizedTest @EnumSource(Rol.class) void cadaRolTienePermisosReales(Rol rol) throws Exception {
  cuenta("rol@test.cl",rol);String jwt=token("rol@test.cl");
  mvc.perform(get("/api/usuarios/me").header("Authorization","Bearer "+jwt)).andExpect(status().isOk()).andExpect(jsonPath("$.rol").value(rol.name()));
  mvc.perform(get("/api/usuarios").header("Authorization","Bearer "+jwt)).andExpect(status().is(rol==Rol.ADMINISTRADOR?200:403));
  var datos=Map.of("titulo","Contenido de prueba","categoria","Prueba","duracion","5 minutos","descripcion","Descripción","detalle","Pasos de prueba","videoUrl","https://example.com/video.mp4");
  for(String modulo:List.of("cursos","recetas","videos")) {
   boolean permite=rol==Rol.ADMINISTRADOR || (rol==Rol.INSTRUCTOR&&!modulo.equals("recetas")) || (rol==Rol.EDITOR&&modulo.equals("recetas"));
   mvc.perform(get("/api/"+modulo).header("Authorization","Bearer "+jwt)).andExpect(status().isOk());
   var r=mvc.perform(post("/api/"+modulo).header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(datos))).andExpect(status().is(permite?201:403)).andReturn();
   if(permite) {
    long id=json.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    mvc.perform(put("/api/"+modulo+"/"+id).header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(datos))).andExpect(status().isOk());
    mvc.perform(delete("/api/"+modulo+"/"+id).header("Authorization","Bearer "+jwt)).andExpect(status().isNoContent());
   } else {
    mvc.perform(put("/api/"+modulo+"/1").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(datos))).andExpect(status().isForbidden());
    mvc.perform(delete("/api/"+modulo+"/1").header("Authorization","Bearer "+jwt)).andExpect(status().isForbidden());
   }
  }
  mvc.perform(post("/api/contenidos").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().is(rol==Rol.ADMINISTRADOR?405:403));
 }
 @Test void registroPublicoNoAsignaPrivilegios() throws Exception {
  mvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Usuario Prueba\",\"correo\":\"nuevo@test.cl\",\"telefono\":\"912345678\",\"password\":\"Martini2026\",\"rol\":\"ADMINISTRADOR\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("ESTUDIANTE")).andExpect(jsonPath("$.passwordHash").doesNotExist());
 }
 @Test void codigoEsPrivadoDeUnUsoYCierraSesiones() throws Exception {
  var u=cuenta("codigo@test.cl",Rol.ESTUDIANTE);String jwt=token(u.getCorreo());String codigo=codigo(jwt);
  assertTrue(codigo.matches("[a-f0-9]{48}"));assertNotEquals(codigo,usuarios.findById(u.getIdUsuario()).orElseThrow().getRecuperacionHash());
  mvc.perform(get("/api/usuarios/me").header("Authorization","Bearer "+jwt)).andExpect(jsonPath("$.recuperacionHash").doesNotExist()).andExpect(jsonPath("$.codigo").doesNotExist());
  recuperar(u.getCorreo().toUpperCase(),codigo,"NuevaMartini2026").andExpect(status().isOk());
  assertNull(usuarios.findById(u.getIdUsuario()).orElseThrow().getRecuperacionHash());
  mvc.perform(get("/api/usuarios/me").header("Authorization","Bearer "+jwt)).andExpect(status().isUnauthorized());
  recuperar(u.getCorreo(),codigo,"OtraMartini2026").andExpect(status().isBadRequest());
  mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON).content("{\"correo\":\"codigo@test.cl\",\"password\":\"Martini2026\"}")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/usuarios/me").header("Authorization","Bearer "+token(u.getCorreo(),"NuevaMartini2026"))).andExpect(status().isOk());
 }
 @Test void generaOtroCodigoInvalidaElAnteriorYExigeClave() throws Exception {
  cuenta("codigo@test.cl",Rol.ESTUDIANTE);String jwt=token("codigo@test.cl");String anterior=codigo(jwt);String nuevo=codigo(jwt);
  assertNotEquals(anterior,nuevo);recuperar("codigo@test.cl",anterior,"NuevaMartini2026").andExpect(status().isBadRequest());
  mvc.perform(post("/api/usuarios/recuperacion-codigo").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"incorrecta\"}")).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/usuarios/recuperacion-codigo").contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"Martini2026\"}")).andExpect(status().isUnauthorized());
  recuperar("codigo@test.cl",nuevo,"NuevaMartini2026").andExpect(status().isOk());
 }
 @Test void intentosSeLimitanSinBloquearLogin() throws Exception {
  var u=cuenta("codigo@test.cl",Rol.ESTUDIANTE);String jwt=token(u.getCorreo());String codigo=codigo(jwt);
  for(int i=0;i<5;i++)recuperar(u.getCorreo(),"0".repeat(48),"NuevaMartini2026").andExpect(status().isBadRequest());
  recuperar(u.getCorreo(),codigo,"NuevaMartini2026").andExpect(status().isBadRequest());
  assertNotNull(token(u.getCorreo()));
  u=usuarios.findById(u.getIdUsuario()).orElseThrow();u.setBloqueoRecuperacion(java.time.Instant.now().minusSeconds(1));usuarios.save(u);
  recuperar(u.getCorreo(),codigo,"NuevaMartini2026").andExpect(status().isOk());
 }
 @Test void datosInvalidosYCuentaInexistenteNoCambianClaves() throws Exception {
  cuenta("codigo@test.cl",Rol.ESTUDIANTE);
  recuperar("noexiste@test.cl","0".repeat(48),"NuevaMartini2026").andExpect(status().isBadRequest());
  recuperar("codigo@test.cl","0".repeat(48),"NuevaMartini2026").andExpect(status().isBadRequest());
  recuperar("codigo@test.cl","corto","NuevaMartini2026").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores.codigo").exists());
  recuperar("codigo@test.cl","0".repeat(48),"12345678").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores.password").exists());
  var u=usuarios.findByCorreo("codigo@test.cl").orElseThrow();String jwt=token(u.getCorreo());String codigo=codigo(jwt);u.setActivo(false);usuarios.save(u);
  recuperar(u.getCorreo(),codigo,"NuevaMartini2026").andExpect(status().isBadRequest());
  mvc.perform(get("/api/usuarios/me").header("Authorization","Bearer "+jwt)).andExpect(status().isUnauthorized());
 }
 @Test void soloAdministradorCambiaRolesYDebeQuedarUno() throws Exception {
  var admin=cuenta("admin@test.cl",Rol.ADMINISTRADOR);var alumno=cuenta("alumno@test.cl",Rol.ESTUDIANTE);
  String jwt=token(admin.getCorreo()),viejo=token(alumno.getCorreo());
  mvc.perform(put("/api/usuarios/"+alumno.getIdUsuario()+"/rol").header("Authorization","Bearer "+viejo).contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"EDITOR\"}")).andExpect(status().isForbidden());
  mvc.perform(put("/api/usuarios/"+alumno.getIdUsuario()+"/rol").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"EDITOR\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("EDITOR"));
  mvc.perform(get("/api/usuarios/me").header("Authorization","Bearer "+viejo)).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/usuarios/me").header("Authorization","Bearer "+token(alumno.getCorreo()))).andExpect(jsonPath("$.rol").value("EDITOR"));
  mvc.perform(put("/api/usuarios/"+admin.getIdUsuario()+"/rol").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"ESTUDIANTE\"}")).andExpect(status().isBadRequest());
  mvc.perform(put("/api/usuarios/999999/rol").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"EDITOR\"}")).andExpect(status().isBadRequest());
  mvc.perform(put("/api/usuarios/"+alumno.getIdUsuario()+"/rol").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"INVENTADO\"}")).andExpect(status().isBadRequest());
 }
 @Test void perfilActualizaSoloLaCuentaAutenticada() throws Exception {
  var u=cuenta("perfil@test.cl",Rol.ESTUDIANTE);var otro=cuenta("otro@test.cl",Rol.ESTUDIANTE);String jwt=token(u.getCorreo());
  mvc.perform(put("/api/usuarios/me").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Nombre Nuevo\",\"telefono\":\"987654321\",\"idUsuario\":"+otro.getIdUsuario()+",\"rol\":\"ADMINISTRADOR\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Nombre Nuevo")).andExpect(jsonPath("$.rol").value("ESTUDIANTE"));
  assertEquals("Nombre Nuevo",usuarios.findById(u.getIdUsuario()).orElseThrow().getNombre());
  assertEquals("Usuario Prueba",usuarios.findById(otro.getIdUsuario()).orElseThrow().getNombre());
  mvc.perform(put("/api/usuarios/me").header("Authorization","Bearer "+jwt).contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"\",\"telefono\":\"abc\"}"))
   .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores.nombre").exists()).andExpect(jsonPath("$.errores.telefono").exists());
 }
}
