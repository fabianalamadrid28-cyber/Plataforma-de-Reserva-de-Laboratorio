package com.reservas.controller;

import dao.HorarioDAO;
import modelo.Horario;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/horarios")
public class HorarioController {

    private static final DateTimeFormatter HORA_FORMATTER =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.US);

    private final HorarioDAO horarioDAO;

    public HorarioController() {
        this.horarioDAO = new HorarioDAO();
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listarHorarios(
            @RequestParam(defaultValue = "false") boolean todos) throws SQLException {

        List<Horario> horarios = todos ? horarioDAO.listarTodos() : horarioDAO.listarActivos();
        List<Map<String, Object>> respuesta = new ArrayList<>();

        for (Horario h : horarios) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("idHorario", h.getIdHorario());
            item.put("horaInicio", h.getHoraInicio().toString());
            item.put("horaFin", h.getHoraFin().toString());
            item.put("etiqueta",
                    h.getHoraInicio().format(HORA_FORMATTER)
                            + " - "
                            + h.getHoraFin().format(HORA_FORMATTER));
            item.put("estado", h.getEstado());
            respuesta.add(item);
        }

        return ResponseEntity.ok(respuesta);
    }
}
