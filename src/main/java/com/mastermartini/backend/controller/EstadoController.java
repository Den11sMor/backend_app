package com.mastermartini.backend.controller;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Permite verificar el arranque sin registrar usuarios ni mostrar secretos.
@RestController
public class EstadoController {
    private final JdbcTemplate jdbc;

    public EstadoController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/estado")
    public ResponseEntity<Map<String, String>> estado() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of("aplicacion", "master-martini", "baseDatos", "disponible"));
        } catch (DataAccessException error) {
            return ResponseEntity.status(503).body(
                    Map.of("aplicacion", "master-martini", "baseDatos", "no disponible"));
        }
    }
}
