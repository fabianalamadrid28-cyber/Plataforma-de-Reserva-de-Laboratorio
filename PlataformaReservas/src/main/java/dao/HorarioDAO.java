package dao;

import conexion.Conexion;
import modelo.Horario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class HorarioDAO {

    public List<Horario> listarActivos() throws SQLException {
        return listarPorSql("""
            SELECT id_horario, hora_inicio, hora_fin, estado
            FROM horario
            WHERE estado = 'ACTIVO'
            ORDER BY hora_inicio
            """);
    }

    public List<Horario> listarTodos() throws SQLException {
        return listarPorSql("""
            SELECT id_horario, hora_inicio, hora_fin, estado
            FROM horario
            ORDER BY hora_inicio
            """);
    }

    private List<Horario> listarPorSql(String sql) throws SQLException {
        List<Horario> horarios = new ArrayList<>();

        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Horario horario = new Horario();
                horario.setIdHorario(rs.getLong("id_horario"));
                horario.setHoraInicio(rs.getTime("hora_inicio").toLocalTime());
                horario.setHoraFin(rs.getTime("hora_fin").toLocalTime());
                horario.setEstado(rs.getString("estado"));
                horarios.add(horario);
            }
        }

        return horarios;
    }
}
