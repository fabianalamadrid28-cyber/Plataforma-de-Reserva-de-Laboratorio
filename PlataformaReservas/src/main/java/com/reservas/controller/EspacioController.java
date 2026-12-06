package com.reservas.controller;

import dao.EspacioDAO;
import modelo.Espacio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/espacios")
public class EspacioController {

    private static final Set<String> ESTADOS_VALIDOS =
            Set.of("DISPONIBLE", "MANTENIMIENTO", "INACTIVO");
    private static final Set<String> TIPOS_VALIDOS =
            Set.of("LABORATORIO", "AULA", "OTRO");

    private final EspacioDAO espacioDAO;

    public EspacioController() {
        this.espacioDAO = new EspacioDAO();
    }

    @GetMapping
    public ResponseEntity<List<Espacio>> listarEspacios(
            @RequestParam(required = false) Long idSede,
            @RequestParam(defaultValue = "false") boolean soloDisponibles) throws SQLException {

        if (idSede != null && soloDisponibles) {
            return ResponseEntity.ok(espacioDAO.listarDisponiblesPorSede(idSede));
        }

        List<Espacio> espacios = espacioDAO.listarTodos();

        if (idSede != null) {
            espacios = espacios.stream()
                    .filter(e -> e.getIdSede() == idSede)
                    .toList();
        }
        if (soloDisponibles) {
            espacios = espacios.stream()
                    .filter(e -> "DISPONIBLE".equals(e.getEstado()))
                    .toList();
        }

        return ResponseEntity.ok(espacios);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable long id) throws SQLException {
        Espacio espacio = espacioDAO.obtenerPorId(id);
        if (espacio == null) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Espacio no encontrado."));
        }
        return ResponseEntity.ok(espacio);
    }

    @PostMapping
    public ResponseEntity<?> crearEspacio(@RequestBody Espacio espacio) throws SQLException {
        if (espacio == null || espacio.getNombre() == null || espacio.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del espacio es obligatorio.");
        }
        if (espacio.getIdSede() <= 0) {
            throw new IllegalArgumentException("Debes seleccionar una sede válida.");
        }
        if (espacio.getCapacidad() <= 0) {
            throw new IllegalArgumentException("La capacidad debe ser mayor a cero.");
        }

        String tipo = (espacio.getTipo() == null || espacio.getTipo().isBlank())
                ? "LABORATORIO"
                : espacio.getTipo().trim().toUpperCase();
        if (!TIPOS_VALIDOS.contains(tipo)) {
            throw new IllegalArgumentException("Tipo de espacio no válido: " + tipo);
        }

        String estado = (espacio.getEstado() == null || espacio.getEstado().isBlank())
                ? "DISPONIBLE"
                : espacio.getEstado().trim().toUpperCase();
        if (!ESTADOS_VALIDOS.contains(estado)) {
            throw new IllegalArgumentException("Estado de espacio no válido: " + estado);
        }

        espacio.setNombre(espacio.getNombre().trim());
        espacio.setTipo(tipo);
        espacio.setEstado(estado);
        if (espacio.getDescripcion() != null) {
            espacio.setDescripcion(espacio.getDescripcion().trim());
        }

        boolean creado = espacioDAO.crearEspacio(espacio);
        if (!creado) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "No se pudo registrar el espacio."));
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(espacio);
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
            throw new IllegalArgumentException("Estado de espacio no válido: " + nuevoEstado);
        }

        boolean actualizado = espacioDAO.actualizarEstado(id, nuevoEstado);
        if (!actualizado) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Espacio no encontrado."));
        }

        return ResponseEntity.ok(espacioDAO.obtenerPorId(id));
    }
}
