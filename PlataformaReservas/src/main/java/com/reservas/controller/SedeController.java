package com.reservas.controller;

import dao.EspacioDAO;
import modelo.Sede;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/sedes")
public class SedeController {

    private final EspacioDAO espacioDAO;

    public SedeController() {
        this.espacioDAO = new EspacioDAO();
    }

    @GetMapping
    public ResponseEntity<List<Sede>> listarSedes() throws SQLException {
        return ResponseEntity.ok(espacioDAO.listarSedesActivas());
    }
}
