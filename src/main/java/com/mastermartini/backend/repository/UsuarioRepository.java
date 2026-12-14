package com.mastermartini.backend.repository;

import com.mastermartini.backend.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);
    long countByRolAndActivoTrue(com.mastermartini.backend.entity.Rol rol);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.rol = :rol and u.activo = true order by u.idUsuario")
    java.util.List<Usuario> bloquearAdministradores(@Param("rol") com.mastermartini.backend.entity.Rol rol);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where lower(u.correo) = lower(:correo)")
    Optional<Usuario> bloquearPorCorreo(@Param("correo") String correo);

    @Query("""
            SELECT u
            FROM Usuario u
            WHERE LOWER(TRIM(u.correo)) = LOWER(TRIM(:correo))
            """)
    Optional<Usuario> findCorreoNormalizado(@Param("correo") String correo);
}
