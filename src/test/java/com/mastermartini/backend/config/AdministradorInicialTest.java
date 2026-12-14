package com.mastermartini.backend.config;
import com.mastermartini.backend.entity.*;
import com.mastermartini.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AdministradorInicialTest {
 @Test void sinConfiguracionNoCreaCuentas(){var repo=mock(UsuarioRepository.class);new AdministradorInicial(repo,mock(PasswordEncoder.class),"","").run();verifyNoInteractions(repo);}
 @Test void rechazaConfiguracionIncompleta(){var r=mock(UsuarioRepository.class);var e=mock(PasswordEncoder.class);assertThrows(IllegalArgumentException.class,()->new AdministradorInicial(r,e,"admin@test.cl","corta").run());assertThrows(IllegalArgumentException.class,()->new AdministradorInicial(r,e,"","ClavePrivada2026").run());}
 @Test void creaUnaCuentaSinExponerSuClave(){var r=mock(UsuarioRepository.class);var e=mock(PasswordEncoder.class);when(r.findByCorreo("admin@test.cl")).thenReturn(Optional.empty());when(e.encode("ClavePrivada2026")).thenReturn("hash");new AdministradorInicial(r,e," ADMIN@test.cl ","ClavePrivada2026").run();verify(r).save(argThat(u->u.getRol()==Rol.ADMINISTRADOR&&u.getPasswordHash().equals("hash")&&u.getCorreo().equals("admin@test.cl")));}
 @Test void noReemplazaUnaCuentaExistente(){var r=mock(UsuarioRepository.class);var e=mock(PasswordEncoder.class);when(r.findByCorreo("admin@test.cl")).thenReturn(Optional.of(new Usuario()));new AdministradorInicial(r,e,"admin@test.cl","ClavePrivada2026").run();verify(r,never()).save(any());verifyNoInteractions(e);}
}
