package com.mastermartini.backend;

import com.mastermartini.backend.controller.EstadoController;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EstadoControllerTest {
    @Test void informaQueLaBaseRespondeSinExponerCredenciales() {
        var jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT 1", Integer.class)).thenReturn(1);
        var respuesta = new EstadoController(jdbc).estado();
        assertEquals(200, respuesta.getStatusCode().value());
        assertEquals("master-martini", respuesta.getBody().get("aplicacion"));
        assertEquals("disponible", respuesta.getBody().get("baseDatos"));
        assertEquals(2, respuesta.getBody().size());
    }

    @Test void devuelve503SiLaBaseNoResponde() {
        var jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT 1", Integer.class))
                .thenThrow(new DataAccessResourceFailureException("detalle privado"));
        var respuesta = new EstadoController(jdbc).estado();
        assertEquals(503, respuesta.getStatusCode().value());
        assertEquals("no disponible", respuesta.getBody().get("baseDatos"));
        assertFalse(respuesta.getBody().toString().contains("detalle privado"));
    }
}
