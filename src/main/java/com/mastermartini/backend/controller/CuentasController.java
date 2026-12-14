package com.mastermartini.backend.controller;
import com.mastermartini.backend.entity.*;
import com.mastermartini.backend.service.CuentasService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/usuarios")
public class CuentasController {
 private final CuentasService cuentas;
 public CuentasController(CuentasService cuentas) {this.cuentas=cuentas;}
 public record Clave(@NotBlank @Size(max=128) String password) {}
 public record CambioRol(@NotNull Rol rol) {}
 public record EditarPerfil(@NotBlank @Size(min=3,max=60) String nombre,
  @NotBlank @Pattern(regexp="\\+?[0-9]{8,12}",message="Ingresa un teléfono válido") String telefono) {}
 public record Recuperar(@NotBlank @Email @Size(max=150) String correo,
  @NotBlank @Pattern(regexp="(?i)[a-f0-9 -]{48,80}",message="Ingresa tu código personal completo") String codigo,
  @NotBlank @com.mastermartini.backend.shared.ClaveValida String password) {}
 public record Perfil(long idUsuario,String nombre,String correo,String telefono,String foto,Rol rol) {
  public static Perfil desde(Usuario u){return new Perfil(u.getIdUsuario(),u.getNombre(),u.getCorreo(),u.getTelefono(),u.getFoto(),u.getRol());}
 }
 @GetMapping("/me") public Perfil me(Principal p){return Perfil.desde(cuentas.actual(p.getName()));}
 @PutMapping("/me") public Perfil editar(Principal p,@Valid @RequestBody EditarPerfil datos){return Perfil.desde(cuentas.editarPerfil(p.getName(),datos.nombre(),datos.telefono()));}
 @PutMapping("/{id}/rol") public Perfil rol(@PathVariable long id,@Valid @RequestBody CambioRol datos){return Perfil.desde(cuentas.cambiarRol(id,datos.rol()));}
 @PostMapping("/recuperacion-codigo") public Map<String,String> codigo(Principal p,@Valid @RequestBody Clave datos){return Map.of("codigo",cuentas.generarCodigo(p.getName(),datos.password()));}
 @PostMapping("/recuperar") public ResponseEntity<?> recuperar(@Valid @RequestBody Recuperar datos){
  if(!cuentas.recuperar(datos.correo(),datos.codigo(),datos.password())) return ResponseEntity.badRequest().body(Map.of("mensaje","No se pudo verificar la recuperación. Revisa los datos o espera si agotaste los intentos."));
  return ResponseEntity.ok(Map.of("mensaje","Contraseña actualizada. Inicia sesión y genera un nuevo código personal."));
 }
}
