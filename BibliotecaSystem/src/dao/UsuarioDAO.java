package dao;

import conexion.ConexionBD;
import modelo.Rol;
import modelo.Usuario;
import util.CifradoContrasena;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;

public class UsuarioDAO {

    public Usuario autenticar(String usuario, String contrasena) throws SQLException {
        String sql = "SELECT u.id_usuario, u.usuario, u.contrasena, u.estado, " +
                     "r.id_rol, r.nombre AS rol, " +
                     "COALESCE(u.id_estudiante, 0) AS id_estudiante, " +
                     "e.nombres || ' ' || e.apellidos AS nombre_completo " +
                     "FROM usuarios u " +
                     "JOIN roles r ON u.id_rol = r.id_rol " +
                     "LEFT JOIN estudiantes e ON u.id_estudiante = e.id_estudiante " +
                     "WHERE u.usuario = ? AND u.estado = TRUE";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && CifradoContrasena.coincide(contrasena, rs.getString("contrasena"))) {
                    Rol rol = new Rol(rs.getInt("id_rol"), rs.getString("rol"));
                    Usuario autenticado = new Usuario(
                        rs.getInt("id_usuario"),
                        rs.getString("usuario"),
                        "",
                        rol,
                        rs.getBoolean("estado"),
                        rs.getInt("id_estudiante")
                    );
                    autenticado.setNombreCompleto(rs.getString("nombre_completo"));
                    return autenticado;
                }
            }
        }
        return null;
    }

    public ArrayList<Usuario> listarUsuarios() {
        ArrayList<Usuario> lista = new ArrayList<>();
        String sql = "SELECT u.id_usuario, u.usuario, u.estado, r.id_rol, r.nombre AS rol " +
                "FROM usuarios u " +
                "JOIN roles r ON u.id_rol = r.id_rol " +
                "WHERE r.nombre <> 'ESTUDIANTE' " +
                "ORDER BY u.usuario";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Rol rol = new Rol(rs.getInt("id_rol"), rs.getString("rol"));
                lista.add(new Usuario(
                    rs.getInt("id_usuario"),
                    rs.getString("usuario"),
                    "",
                    rol,
                    rs.getBoolean("estado"),
                    0
                ));
            }
        } catch (Exception e) {
            System.out.println("Error al listar usuarios: " + e.getMessage());
        }
        return lista;
    }

    public ArrayList<Rol> listarRoles() {
        ArrayList<Rol> lista = new ArrayList<>();
        String sql = "SELECT id_rol, nombre FROM roles WHERE nombre <> 'ESTUDIANTE' ORDER BY nombre";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Rol(rs.getInt("id_rol"), rs.getString("nombre")));
            }
        } catch (Exception e) {
            System.out.println("Error al listar roles: " + e.getMessage());
        }
        return lista;
    }

    public boolean registrarUsuario(Usuario u) {
        String sql = "INSERT INTO usuarios (usuario, contrasena, id_rol, estado) VALUES (?,?,?,TRUE)";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, u.getUsuario());
            ps.setString(2, CifradoContrasena.cifrar(u.getContrasena()));
            ps.setInt(3, u.getRol().getIdRol());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error al registrar usuario: " + e.getMessage());
            return false;
        }
    }

    public boolean actualizarUsuario(Usuario u) {
        boolean cambiaContrasena = u.getContrasena() != null && !u.getContrasena().isEmpty();
        String sql = cambiaContrasena
            ? "UPDATE usuarios SET usuario=?, contrasena=?, id_rol=? WHERE id_usuario=?"
            : "UPDATE usuarios SET usuario=?, id_rol=? WHERE id_usuario=?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            int indice = 1;
            ps.setString(indice++, u.getUsuario());
            if (cambiaContrasena) {
                ps.setString(indice++, CifradoContrasena.cifrar(u.getContrasena()));
            }
            ps.setInt(indice++, u.getRol().getIdRol());
            ps.setInt(indice, u.getIdUsuario());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error al actualizar usuario: " + e.getMessage());
            return false;
        }
    }

    public boolean eliminarUsuario(int idUsuario) {
        String sql = "DELETE FROM usuarios WHERE id_usuario = ?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error al eliminar usuario: " + e.getMessage());
            return false;
        }
    }

    public String obtenerContrasena(int idUsuario) {
        String sql = "SELECT contrasena FROM usuarios WHERE id_usuario = ?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return CifradoContrasena.descifrar(rs.getString("contrasena"));
                }
            }
        } catch (Exception e) {
            System.out.println("Error al obtener contraseña: " + e.getMessage());
        }
        return null;
    }

    public String obtenerEstudianteVinculado(int idUsuario) {
        String sql = "SELECT e.nombres || ' ' || e.apellidos || ' (' || e.codigo || ')' AS estudiante " +
                     "FROM usuarios u " +
                     "LEFT JOIN estudiantes e ON u.id_estudiante = e.id_estudiante " +
                     "WHERE u.id_usuario = ?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getString("estudiante") != null) {
                    return rs.getString("estudiante");
                }
            }
        } catch (Exception e) {
            System.out.println("Error al obtener estudiante vinculado: " + e.getMessage());
        }
        return "Sin vincular";
    }
    public Usuario buscarPorEstudiante(int idEstudiante) {
        String sql = "SELECT u.id_usuario, u.usuario, u.estado, r.id_rol, r.nombre AS rol " +
                     "FROM usuarios u " +
                     "JOIN roles r ON u.id_rol = r.id_rol " +
                     "WHERE u.id_estudiante = ?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Rol rol = new Rol(rs.getInt("id_rol"), rs.getString("rol"));
                    return new Usuario(
                        rs.getInt("id_usuario"),
                        rs.getString("usuario"),
                        "",
                        rol,
                        rs.getBoolean("estado"),
                        idEstudiante
                    );
                }
            }
        } catch (Exception e) {
            System.out.println("Error al buscar cuenta del estudiante: " + e.getMessage());
        }
        return null;
    }

    public boolean crearCuentaEstudiante(int idEstudiante, String usuario, String contrasena) {
        String sql = "INSERT INTO usuarios (usuario, contrasena, id_rol, estado, id_estudiante) " +
                     "VALUES (?, ?, (SELECT id_rol FROM roles WHERE nombre = 'ESTUDIANTE'), TRUE, ?)";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, usuario);
            ps.setString(2, CifradoContrasena.cifrar(contrasena));
            ps.setInt(3, idEstudiante);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error al crear cuenta del estudiante: " + e.getMessage());
            return false;
        }
    }

    public boolean restablecerContrasena(int idUsuario, String contrasena) {
        String sql = "UPDATE usuarios SET contrasena = ?, estado = TRUE WHERE id_usuario = ?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, CifradoContrasena.cifrar(contrasena));
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error al restablecer contraseña: " + e.getMessage());
            return false;
        }
    }

    public boolean cambiarEstadoCuentaEstudiante(int idEstudiante, boolean activo) {
        String sql = "UPDATE usuarios SET estado = ? WHERE id_estudiante = ?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idEstudiante);
            ps.executeUpdate();
            return true;
        } catch (Exception e) {
            System.out.println("Error al cambiar estado de la cuenta: " + e.getMessage());
            return false;
        }
    }
    public boolean existeUsuario(String usuario, int excluirIdUsuario) throws SQLException {
        String sql = "SELECT 1 FROM usuarios WHERE LOWER(usuario) = LOWER(?) AND id_usuario <> ?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, usuario);
            ps.setInt(2, excluirIdUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int contarAdministradoresActivos() throws SQLException {
        String sql = "SELECT COUNT(*) FROM usuarios u JOIN roles r ON u.id_rol = r.id_rol " +
                     "WHERE UPPER(r.nombre) LIKE 'ADMIN%' AND u.estado = TRUE";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public String obtenerRolDeUsuario(int idUsuario) throws SQLException {
        String sql = "SELECT r.nombre FROM usuarios u JOIN roles r ON u.id_rol = r.id_rol " +
                     "WHERE u.id_usuario = ?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }
}