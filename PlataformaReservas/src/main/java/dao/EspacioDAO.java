
package dao;

import conexion.Conexion;
import modelo.Espacio;
import modelo.Sede;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Giuss
 */

public class EspacioDAO {
    public List<Sede> listarSedesActivas() throws SQLException {

        List<Sede> sedes = new ArrayList<>();

        String sql = """
            SELECT id_sede, nombre, direccion, estado
            FROM sede
            WHERE estado = 'ACTIVA'
            ORDER BY nombre
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Sede sede = new Sede();

                sede.setIdSede(rs.getLong("id_sede"));
                sede.setNombre(rs.getString("nombre"));
                sede.setDireccion(rs.getString("direccion"));
                sede.setEstado(rs.getString("estado"));

                sedes.add(sede);
            }
        }

        return sedes;
    }

    public List<Espacio> listarDisponiblesPorSede(
            long idSede) throws SQLException {

        List<Espacio> espacios = new ArrayList<>();

        String sql = """
            SELECT id_espacio, id_sede, nombre, tipo,
                   capacidad, descripcion, estado
            FROM espacio
            WHERE id_sede = ?
              AND estado = 'DISPONIBLE'
            ORDER BY nombre
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idSede);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Espacio espacio = new Espacio();

                    espacio.setIdEspacio(
                        rs.getLong("id_espacio"));
                    espacio.setIdSede(
                        rs.getLong("id_sede"));
                    espacio.setNombre(
                        rs.getString("nombre"));
                    espacio.setTipo(
                        rs.getString("tipo"));
                    espacio.setCapacidad(
                        rs.getInt("capacidad"));
                    espacio.setDescripcion(
                        rs.getString("descripcion"));
                    espacio.setEstado(
                        rs.getString("estado"));

                    espacios.add(espacio);
                }
            }
        }

        return espacios;
    }

    public List<Espacio> listarTodos() throws SQLException {

        List<Espacio> espacios = new ArrayList<>();

        String sql = """
            SELECT id_espacio, id_sede, nombre, tipo,
                   capacidad, descripcion, estado
            FROM espacio
            ORDER BY id_sede, nombre
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                espacios.add(mapearEspacio(rs));
            }
        }

        return espacios;
    }

    public Espacio obtenerPorId(long idEspacio) throws SQLException {

        String sql = """
            SELECT id_espacio, id_sede, nombre, tipo,
                   capacidad, descripcion, estado
            FROM espacio
            WHERE id_espacio = ?
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idEspacio);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearEspacio(rs);
                }
            }
        }

        return null;
    }

    public boolean crearEspacio(Espacio espacio) throws SQLException {

        String sql = """
            INSERT INTO espacio
                (id_sede, nombre, tipo, capacidad, descripcion, estado)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        String tipo = (espacio.getTipo() == null || espacio.getTipo().isBlank())
                ? "LABORATORIO"
                : espacio.getTipo().trim().toUpperCase();
        String estado = (espacio.getEstado() == null || espacio.getEstado().isBlank())
                ? "DISPONIBLE"
                : espacio.getEstado().trim().toUpperCase();

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(
                 sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, espacio.getIdSede());
            ps.setString(2, espacio.getNombre());
            ps.setString(3, tipo);
            ps.setInt(4, espacio.getCapacidad());
            ps.setString(5, espacio.getDescripcion());
            ps.setString(6, estado);

            int filas = ps.executeUpdate();
            if (filas > 0) {
                espacio.setTipo(tipo);
                espacio.setEstado(estado);
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        espacio.setIdEspacio(rs.getLong(1));
                    }
                }
                return true;
            }
        }

        return false;
    }

    public boolean actualizarEstado(long idEspacio, String nuevoEstado)
            throws SQLException {

        String sql = """
            UPDATE espacio
            SET estado = ?
            WHERE id_espacio = ?
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, nuevoEstado);
            ps.setLong(2, idEspacio);

            return ps.executeUpdate() > 0;
        }
    }

    private Espacio mapearEspacio(ResultSet rs) throws SQLException {
        Espacio espacio = new Espacio();
        espacio.setIdEspacio(rs.getLong("id_espacio"));
        espacio.setIdSede(rs.getLong("id_sede"));
        espacio.setNombre(rs.getString("nombre"));
        espacio.setTipo(rs.getString("tipo"));
        espacio.setCapacidad(rs.getInt("capacidad"));
        espacio.setDescripcion(rs.getString("descripcion"));
        espacio.setEstado(rs.getString("estado"));
        return espacio;
    }
}
