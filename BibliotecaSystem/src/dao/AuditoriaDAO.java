package dao;

import conexion.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public class AuditoriaDAO {
    private static final int MAX_USUARIO = 50;
    private static final int MAX_ROL = 50;
    private static final int MAX_ACCION = 60;
    private static final int MAX_DETALLE = 300;

    public void insertar(Integer idUsuario, String usuario, String rol, String accion, String detalle)
            throws SQLException {
        String sql = "INSERT INTO auditoria (id_usuario, usuario, rol, accion, detalle) VALUES (?, ?, ?, ?, ?)";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            if (idUsuario == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, idUsuario);
            }
            ps.setString(2, recortar(usuario == null || usuario.isBlank() ? "(desconocido)" : usuario, MAX_USUARIO));
            ps.setString(3, recortar(rol, MAX_ROL));
            ps.setString(4, recortar(accion, MAX_ACCION));
            ps.setString(5, recortar(detalle, MAX_DETALLE));
            ps.executeUpdate();
        }
    }

    private String recortar(String valor, int maximo) {
        if (valor == null) {
            return null;
        }
        return valor.length() <= maximo ? valor : valor.substring(0, maximo - 1) + "…";
    }
}
