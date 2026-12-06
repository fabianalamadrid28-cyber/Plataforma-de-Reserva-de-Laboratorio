package com.reservas.controller;

import jakarta.servlet.http.HttpSession;
import modelo.Usuario;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import servicio.AutenticacionServicio;

import java.sql.SQLException;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String SESSION_USER_KEY = "usuario";
    private final AutenticacionServicio autenticacionServicio;

    public AuthController() {
        this.autenticacionServicio = new AutenticacionServicio();
    }

    @PostMapping("/login")
    public ResponseEntity<?> iniciarSesion(
            @RequestBody Map<String, String> credenciales,
            HttpSession session) throws SQLException {

        String correo = credenciales != null ? credenciales.get("correo") : null;
        String clave = credenciales != null ? credenciales.get("clave") : null;

        try {
            Usuario usuario = autenticacionServicio.iniciarSesion(correo, clave);
            usuario.setClave(null);
            session.setAttribute(SESSION_USER_KEY, usuario);
            return ResponseEntity.ok(usuario);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registrar(
            @RequestBody Usuario usuario,
            HttpSession session) throws SQLException {

        autenticacionServicio.registrar(usuario);
        usuario.setClave(null);
        session.setAttribute(SESSION_USER_KEY, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(usuario);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> cerrarSesion(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("mensaje", "Sesión cerrada correctamente."));
    }

    @GetMapping("/sesion")
    public ResponseEntity<?> obtenerSesionActiva(HttpSession session) {
        Object usuario = session.getAttribute(SESSION_USER_KEY);
        if (usuario == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "No hay sesión activa."));
        }
        return ResponseEntity.ok(usuario);
    }
}
