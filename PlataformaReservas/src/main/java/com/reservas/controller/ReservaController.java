package com.reservas.controller;

import dao.ReservaDAO;
import modelo.Reserva;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import servicio.ReservaServicio;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private static final Set<String> ESTADOS_VALIDOS =
            Set.of("PENDIENTE", "CONFIRMADA", "CANCELADA");

    private final ReservaServicio reservaServicio;
    private final ReservaDAO reservaDAO;

    public ReservaController() {
        this.reservaServicio = new ReservaServicio();
        this.reservaDAO = new ReservaDAO();
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listarReservas(
            @RequestParam(required = false) Long usuario,
            @RequestParam(required = false) Long idUsuario) throws SQLException {

        Long filtroUsuario = usuario != null ? usuario : idUsuario;
        return ResponseEntity.ok(reservaDAO.listarDetalladas(filtroUsuario));
    }

    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<List<Map<String, Object>>> listarPorUsuario(
            @PathVariable long idUsuario) throws SQLException {
        return ResponseEntity.ok(reservaDAO.listarDetalladas(idUsuario));
    }

    @GetMapping("/disponibilidad")
    public ResponseEntity<?> consultarDisponibilidad(
            @RequestParam long idEspacio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Long idHorario) throws SQLException {

        if (idHorario != null) {
            boolean disponible = reservaDAO.verificarDisponibilidad(idEspacio, idHorario, fecha);
            return ResponseEntity.ok(Map.of("disponible", disponible));
        }

        return ResponseEntity.ok(reservaDAO.obtenerDisponibilidadPorFecha(idEspacio, fecha));
    }

    @PostMapping
    public ResponseEntity<?> crearReserva(@RequestBody Reserva reserva) throws SQLException {
        reservaServicio.crearReserva(reserva);
        Map<String, Object> detalle = reservaDAO.obtenerDetallePorId(reserva.getIdReserva());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(detalle != null ? detalle : reserva);
    }

    @PutMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelarReserva(
            @PathVariable long id,
            @RequestParam(required = false) Long idUsuario,
            @RequestParam(required = false) Boolean esAdmin,
            @RequestBody(required = false) Map<String, Object> body) throws SQLException {

        boolean admin = Boolean.TRUE.equals(esAdmin);
        Long usuarioId = idUsuario;

        if (body != null) {
            if (body.get("esAdmin") instanceof Boolean flag) {
                admin = flag;
            }
            if (usuarioId == null && body.get("idUsuario") instanceof Number num) {
                usuarioId = num.longValue();
            }
        }

        boolean cancelada;
        if (admin) {
            cancelada = reservaDAO.cancelarReservaAdmin(id);
        } else {
            if (usuarioId == null || usuarioId <= 0) {
                throw new IllegalArgumentException(
                        "Debes indicar el identificador del usuario para cancelar.");
            }
            cancelada = reservaDAO.cancelarReserva(id, usuarioId);
        }

        if (!cancelada) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error",
                            "No se pudo cancelar la reserva. Verifica que exista y esté activa."));
        }

        return ResponseEntity.ok(reservaDAO.obtenerDetallePorId(id));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<?> actualizarEstado(
            @PathVariable long id,
            @RequestBody Map<String, String> body) throws SQLException {

        String nuevoEstado = body != null ? body.get("estado") : null;
        if (nuevoEstado == null || nuevoEstado.isBlank()) {
            throw new IllegalArgumentException("El nuevo estado es obligatorio.");
        }

        nuevoEstado = nuevoEstado.trim().toUpperCase();
        if (!ESTADOS_VALIDOS.contains(nuevoEstado)) {
            throw new IllegalArgumentException("Estado de reserva no válido: " + nuevoEstado);
        }

        boolean actualizada = reservaDAO.actualizarEstado(id, nuevoEstado);
        if (!actualizada) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Reserva no encontrada."));
        }

        return ResponseEntity.ok(reservaDAO.obtenerDetallePorId(id));
    }
}
