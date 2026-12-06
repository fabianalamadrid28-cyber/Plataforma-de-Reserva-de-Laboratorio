
package conexion;


/**
 *
 * @author Giuss
 */

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexion {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/reservas_academicas"
            + "?serverTimezone=America/Lima"
            + "&useSSL=false"
            + "&allowPublicKeyRetrieval=true";

    private static final String DEFAULT_USUARIO = "root";
    private static final String DEFAULT_CLAVE = "jojo_yisus$97";

    private static String obtenerEnv(String clave, String valorPorDefecto) {
        String valor = System.getenv(clave);
        return (valor != null && !valor.isBlank()) ? valor : valorPorDefecto;
    }

    public static Connection conectar() throws SQLException {
        String url = obtenerEnv("DB_URL", DEFAULT_URL);
        String usuario = obtenerEnv("DB_USER", DEFAULT_USUARIO);
        String clave = obtenerEnv("DB_PASSWORD", DEFAULT_CLAVE);

        return DriverManager.getConnection(
                url,
                usuario,
                clave
        );
    }
}
