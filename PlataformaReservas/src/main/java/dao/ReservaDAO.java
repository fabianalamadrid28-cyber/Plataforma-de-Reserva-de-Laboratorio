
package dao;

import conexion.Conexion;
import modelo.Reserva;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 *
 * @author Giuss
 */

public class ReservaDAO {
    public boolean crearReserva(Reserva reserva)
            throws SQLException {

        if (reserva.getFecha() == null
                || reserva.getFecha().isBefore(
                    java.time.LocalDate.now())) {
            return false;
        }

        String sqlEspacio = """
            SELECT estado
            FROM espacio
            WHERE id_espacio = ?
            FOR UPDATE
            """;

        String sqlHorario = """
            SELECT hora_inicio, hora_fin
            FROM horario
            WHERE id_horario = ?
              AND estado = 'ACTIVO'
            """;

        String sqlConflicto = """
            SELECT COUNT(*)
            FROM reserva r
            INNER JOIN horario h
                ON r.id_horario = h.id_horario
            WHERE r.id_espacio = ?
              AND r.fecha = ?
              AND r.estado <> 'CANCELADA'
              AND h.hora_inicio < ?
              AND h.hora_fin > ?
            """;

        String sqlInsertar = """
            INSERT INTO reserva
                (id_usuario, id_espacio, id_horario,
                 fecha, motivo, estado)
            VALUES (?, ?, ?, ?, ?, 'CONFIRMADA')
            """;

        try (Connection con = Conexion.conectar()) {

            con.setAutoCommit(false);

            try {
                // Bloquear temporalmente el espacio para
                // coordinar reservas simultáneas.
                try (PreparedStatement ps =
                        con.prepareStatement(sqlEspacio)) {

                    ps.setLong(1, reserva.getIdEspacio());

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()
                                || !"DISPONIBLE".equals(
                                    rs.getString("estado"))) {
                            con.rollback();
                            return false;
                        }
                    }
                }

                Time horaInicio;
                Time horaFin;

                // Verificar que el horario exista y esté activo.
                try (PreparedStatement ps =
                        con.prepareStatement(sqlHorario)) {

                    ps.setLong(1, reserva.getIdHorario());

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            return false;
                        }

                        horaInicio = rs.getTime("hora_inicio");
                        horaFin = rs.getTime("hora_fin");
                    }
                }

                // Detectar intervalos que se superponen.
                try (PreparedStatement ps =
                        con.prepareStatement(sqlConflicto)) {

                    ps.setLong(1, reserva.getIdEspacio());
                    ps.setDate(2, Date.valueOf(reserva.getFecha()));
                    ps.setTime(3, horaFin);
                    ps.setTime(4, horaInicio);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            con.rollback();
                            return false;
                        }
                    }
                }

                // Registrar la reserva si no hay conflicto.
                try (PreparedStatement ps =
                        con.prepareStatement(
                            sqlInsertar,
                            Statement.RETURN_GENERATED_KEYS)) {

                    ps.setLong(1, reserva.getIdUsuario());
                    ps.setLong(2, reserva.getIdEspacio());
                    ps.setLong(3, reserva.getIdHorario());
                    ps.setDate(4, Date.valueOf(reserva.getFecha()));
                    ps.setString(5, reserva.getMotivo());

                    if (ps.executeUpdate() == 0) {
                        con.rollback();
                        return false;
                    }

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (rs.next()) {
                            reserva.setIdReserva(rs.getLong(1));
                        }
                    }
                }

                con.commit();
                return true;

            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public List<Reserva> listarPorUsuario(long idUsuario)
            throws SQLException {

        List<Reserva> reservas = new ArrayList<>();

        String sql = """
            SELECT id_reserva, id_usuario, id_espacio,
                   id_horario, fecha, motivo, estado,
                   fecha_registro
            FROM reserva
            WHERE id_usuario = ?
            ORDER BY fecha DESC, id_reserva DESC
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Reserva reserva = new Reserva();

                    reserva.setIdReserva(
                        rs.getLong("id_reserva"));
                    reserva.setIdUsuario(
                        rs.getLong("id_usuario"));
                    reserva.setIdEspacio(
                        rs.getLong("id_espacio"));
                    reserva.setIdHorario(
                        rs.getLong("id_horario"));
                    reserva.setFecha(
                        rs.getDate("fecha").toLocalDate());
                    reserva.setMotivo(
                        rs.getString("motivo"));
                    reserva.setEstado(
                        rs.getString("estado"));
                    reserva.setFechaRegistro(
                        rs.getTimestamp("fecha_registro"));

                    reservas.add(reserva);
                }
            }
        }

        return reservas;
    }

    public boolean cancelarReserva(
            long idReserva, long idUsuario) throws SQLException {

        String sql = """
            UPDATE reserva
            SET estado = 'CANCELADA'
            WHERE id_reserva = ?
              AND id_usuario = ?
              AND estado IN ('PENDIENTE', 'CONFIRMADA')
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idReserva);
            ps.setLong(2, idUsuario);

            return ps.executeUpdate() > 0;
        }
    }

    public List<Reserva> listarTodas() throws SQLException {

        List<Reserva> reservas = new ArrayList<>();

        String sql = """
            SELECT id_reserva, id_usuario, id_espacio,
                   id_horario, fecha, motivo, estado,
                   fecha_registro
            FROM reserva
            ORDER BY fecha DESC, id_reserva DESC
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Reserva reserva = new Reserva();
                reserva.setIdReserva(rs.getLong("id_reserva"));
                reserva.setIdUsuario(rs.getLong("id_usuario"));
                reserva.setIdEspacio(rs.getLong("id_espacio"));
                reserva.setIdHorario(rs.getLong("id_horario"));
                reserva.setFecha(rs.getDate("fecha").toLocalDate());
                reserva.setMotivo(rs.getString("motivo"));
                reserva.setEstado(rs.getString("estado"));
                reserva.setFechaRegistro(rs.getTimestamp("fecha_registro"));
                reservas.add(reserva);
            }
        }

        return reservas;
    }

    public List<Map<String, Object>> listarDetalladas(Long idUsuario)
            throws SQLException {

        List<Map<String, Object>> reservas = new ArrayList<>();

        String baseSql = """
            SELECT r.id_reserva, r.id_usuario, r.id_espacio, r.id_horario,
                   r.fecha, r.motivo, r.estado, r.fecha_registro,
                   CONCAT(u.nombres, ' ', u.apellidos) AS usuario_nombre,
                   e.nombre AS espacio_nombre, e.id_sede,
                   s.nombre AS sede_nombre,
                   h.hora_inicio, h.hora_fin
            FROM reserva r
            INNER JOIN usuario u ON r.id_usuario = u.id_usuario
            INNER JOIN espacio e ON r.id_espacio = e.id_espacio
            INNER JOIN sede s ON e.id_sede = s.id_sede
            INNER JOIN horario h ON r.id_horario = h.id_horario
            """;

        String sql = (idUsuario != null)
                ? baseSql + " WHERE r.id_usuario = ? ORDER BY r.fecha DESC, r.id_reserva DESC"
                : baseSql + " ORDER BY r.fecha DESC, r.id_reserva DESC";

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            if (idUsuario != null) {
                ps.setLong(1, idUsuario);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    reservas.add(mapearReservaDetallada(rs));
                }
            }
        }

        return reservas;
    }

    public Map<String, Object> obtenerDetallePorId(long idReserva)
            throws SQLException {

        String sql = """
            SELECT r.id_reserva, r.id_usuario, r.id_espacio, r.id_horario,
                   r.fecha, r.motivo, r.estado, r.fecha_registro,
                   CONCAT(u.nombres, ' ', u.apellidos) AS usuario_nombre,
                   e.nombre AS espacio_nombre, e.id_sede,
                   s.nombre AS sede_nombre,
                   h.hora_inicio, h.hora_fin
            FROM reserva r
            INNER JOIN usuario u ON r.id_usuario = u.id_usuario
            INNER JOIN espacio e ON r.id_espacio = e.id_espacio
            INNER JOIN sede s ON e.id_sede = s.id_sede
            INNER JOIN horario h ON r.id_horario = h.id_horario
            WHERE r.id_reserva = ?
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idReserva);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearReservaDetallada(rs);
                }
            }
        }

        return null;
    }

    public boolean verificarDisponibilidad(
            long idEspacio, long idHorario, LocalDate fecha)
            throws SQLException {

        if (fecha == null || fecha.isBefore(LocalDate.now())) {
            return false;
        }

        String sqlEspacio = """
            SELECT estado
            FROM espacio
            WHERE id_espacio = ?
            """;

        String sqlHorario = """
            SELECT hora_inicio, hora_fin
            FROM horario
            WHERE id_horario = ?
              AND estado = 'ACTIVO'
            """;

        String sqlConflicto = """
            SELECT COUNT(*)
            FROM reserva r
            INNER JOIN horario h ON r.id_horario = h.id_horario
            WHERE r.id_espacio = ?
              AND r.fecha = ?
              AND r.estado <> 'CANCELADA'
              AND h.hora_inicio < ?
              AND h.hora_fin > ?
            """;

        try (Connection con = Conexion.conectar()) {
            try (PreparedStatement ps = con.prepareStatement(sqlEspacio)) {
                ps.setLong(1, idEspacio);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !"DISPONIBLE".equals(rs.getString("estado"))) {
                        return false;
                    }
                }
            }

            Time horaInicio;
            Time horaFin;

            try (PreparedStatement ps = con.prepareStatement(sqlHorario)) {
                ps.setLong(1, idHorario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return false;
                    }
                    horaInicio = rs.getTime("hora_inicio");
                    horaFin = rs.getTime("hora_fin");
                }
            }

            try (PreparedStatement ps = con.prepareStatement(sqlConflicto)) {
                ps.setLong(1, idEspacio);
                ps.setDate(2, Date.valueOf(fecha));
                ps.setTime(3, horaFin);
                ps.setTime(4, horaInicio);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getInt(1) == 0;
                }
            }
        }
    }

    public List<Map<String, Object>> obtenerDisponibilidadPorFecha(
            long idEspacio, LocalDate fecha) throws SQLException {

        List<Map<String, Object>> resultado = new ArrayList<>();
        boolean fechaValida = fecha != null && !fecha.isBefore(LocalDate.now());
        boolean espacioDisponible = false;

        String sqlEspacio = "SELECT estado FROM espacio WHERE id_espacio = ?";
        String sqlHorarios = """
            SELECT h.id_horario, h.hora_inicio, h.hora_fin, h.estado,
                   EXISTS (
                       SELECT 1
                       FROM reserva r
                       INNER JOIN horario rh ON r.id_horario = rh.id_horario
                       WHERE r.id_espacio = ?
                         AND r.fecha = ?
                         AND r.estado <> 'CANCELADA'
                         AND rh.hora_inicio < h.hora_fin
                         AND rh.hora_fin > h.hora_inicio
                   ) AS ocupado
            FROM horario h
            WHERE h.estado = 'ACTIVO'
            ORDER BY h.hora_inicio
            """;

        try (Connection con = Conexion.conectar()) {
            try (PreparedStatement ps = con.prepareStatement(sqlEspacio)) {
                ps.setLong(1, idEspacio);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        espacioDisponible = "DISPONIBLE".equals(rs.getString("estado"));
                    }
                }
            }

            Date fechaSql = Date.valueOf(fecha != null ? fecha : LocalDate.now());

            try (PreparedStatement ps = con.prepareStatement(sqlHorarios)) {
                ps.setLong(1, idEspacio);
                ps.setDate(2, fechaSql);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        LocalTime inicio = rs.getTime("hora_inicio").toLocalTime();
                        LocalTime fin = rs.getTime("hora_fin").toLocalTime();
                        boolean ocupado = rs.getBoolean("ocupado");

                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("idHorario", rs.getLong("id_horario"));
                        item.put("horaInicio", inicio.toString());
                        item.put("horaFin", fin.toString());
                        item.put("etiqueta", formatearEtiquetaHorario(inicio, fin));
                        item.put("estado", rs.getString("estado"));
                        item.put("disponible", fechaValida && espacioDisponible && !ocupado);
                        resultado.add(item);
                    }
                }
            }
        }

        return resultado;
    }

    public boolean cancelarReservaAdmin(long idReserva) throws SQLException {

        String sql = """
            UPDATE reserva
            SET estado = 'CANCELADA'
            WHERE id_reserva = ?
              AND estado IN ('PENDIENTE', 'CONFIRMADA')
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idReserva);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean actualizarEstado(long idReserva, String nuevoEstado)
            throws SQLException {

        String sql = """
            UPDATE reserva
            SET estado = ?
            WHERE id_reserva = ?
            """;

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, nuevoEstado);
            ps.setLong(2, idReserva);
            return ps.executeUpdate() > 0;
        }
    }

    private Map<String, Object> mapearReservaDetallada(ResultSet rs)
            throws SQLException {

        long idReserva = rs.getLong("id_reserva");
        LocalDate fecha = rs.getDate("fecha").toLocalDate();
        LocalTime inicio = rs.getTime("hora_inicio").toLocalTime();
        LocalTime fin = rs.getTime("hora_fin").toLocalTime();

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("idReserva", idReserva);
        item.put("idUsuario", rs.getLong("id_usuario"));
        item.put("usuarioNombre", rs.getString("usuario_nombre"));
        item.put("idEspacio", rs.getLong("id_espacio"));
        item.put("espacioNombre", rs.getString("espacio_nombre"));
        item.put("idSede", rs.getLong("id_sede"));
        item.put("sedeNombre", rs.getString("sede_nombre"));
        item.put("idHorario", rs.getLong("id_horario"));
        item.put("horarioEtiqueta", formatearEtiquetaHorario(inicio, fin));
        item.put("fecha", fecha.toString());
        item.put("motivo", rs.getString("motivo"));
        item.put("estado", rs.getString("estado"));
        item.put("codigoVerificacion",
                String.format("LAB-%d-%04d", fecha.getYear(), idReserva));
        item.put("fechaRegistro", rs.getTimestamp("fecha_registro") != null
                ? rs.getTimestamp("fecha_registro").toInstant().toString()
                : null);
        return item;
    }

    private String formatearEtiquetaHorario(LocalTime inicio, LocalTime fin) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);
        return inicio.format(formatter) + " - " + fin.format(formatter);
    }
}
