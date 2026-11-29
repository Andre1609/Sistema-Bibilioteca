package dao;

import conexion.ConexionBD;
import modelo.Prestamo;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

public class PrestamoDAO {

    private static final String SELECT_LISTADO =
        "SELECT p.id_prestamo, p.fecha_prestamo, p.fecha_vencimiento, p.estado, " +
        "p.id_usuario, p.id_estudiante, " +
        "e.nombres || ' ' || e.apellidos AS nombre_estudiante, " +
        "e.codigo AS codigo_estudiante " +
        "FROM prestamos p " +
        "JOIN estudiantes e ON p.id_estudiante = e.id_estudiante ";

    public ArrayList<Prestamo> listarPrestamosActivos() {
        String sql = SELECT_LISTADO +
                     "WHERE p.estado = 'ACTIVO' ORDER BY p.fecha_vencimiento ASC, p.id_prestamo";
        try {
            return listar(sql);
        } catch (SQLException e) {
            System.out.println("Error al listar préstamos activos: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public ArrayList<Prestamo> listarPrestamosVencidos() throws SQLException {
        String sql = SELECT_LISTADO +
                     "WHERE p.estado = 'ACTIVO' AND p.fecha_vencimiento < CURRENT_DATE " +
                     "ORDER BY p.fecha_vencimiento ASC, p.id_prestamo";
        return listar(sql);
    }

    private ArrayList<Prestamo> listar(String sql) throws SQLException {
        ArrayList<Prestamo> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Prestamo(
                    rs.getInt("id_prestamo"),
                    rs.getDate("fecha_prestamo"),
                    rs.getDate("fecha_vencimiento"),
                    rs.getString("estado"),
                    rs.getInt("id_usuario"),
                    rs.getInt("id_estudiante"),
                    rs.getString("nombre_estudiante"),
                    rs.getString("codigo_estudiante")
                ));
            }
        }
        return lista;
    }

    public int registrarPrestamoCompleto(Prestamo prestamo, int idLibro) throws SQLException {
        String reducir = "UPDATE libros SET stock_disponible = stock_disponible - 1 " +
                         "WHERE id_libro = ? AND estado = TRUE AND stock_disponible > 0";
        String insertarPrestamo = "INSERT INTO prestamos (fecha_prestamo, fecha_vencimiento, " +
                                  "estado, id_usuario, id_estudiante) " +
                                  "VALUES (?, ?, 'ACTIVO', ?, ?) RETURNING id_prestamo";
        String insertarDetalle = "INSERT INTO detalle_prestamo (id_prestamo, id_libro, cantidad) " +
                                 "VALUES (?, ?, 1)";
        try (Connection cn = ConexionBD.getConexion()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(reducir)) {
                    ps.setInt(1, idLibro);
                    if (ps.executeUpdate() == 0) {
                        cn.rollback();
                        return -1;
                    }
                }
                int idPrestamo;
                try (PreparedStatement ps = cn.prepareStatement(insertarPrestamo)) {
                    ps.setDate(1, prestamo.getFechaPrestamo());
                    ps.setDate(2, prestamo.getFechaVencimiento());
                    ps.setInt(3, prestamo.getIdUsuario());
                    ps.setInt(4, prestamo.getIdEstudiante());
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        idPrestamo = rs.getInt(1);
                    }
                }
                try (PreparedStatement ps = cn.prepareStatement(insertarDetalle)) {
                    ps.setInt(1, idPrestamo);
                    ps.setInt(2, idLibro);
                    ps.executeUpdate();
                }
                cn.commit();
                return idPrestamo;
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    public boolean registrarDevolucionCompleta(int idPrestamo, BigDecimal tarifaDiaria) throws SQLException {
        String marcar = "UPDATE prestamos SET estado = 'DEVUELTO' " +
                        "WHERE id_prestamo = ? AND estado = 'ACTIVO'";
        String reponer = "UPDATE libros l SET stock_disponible = " +
                         "LEAST(l.stock_total, l.stock_disponible + dp.cantidad) " +
                         "FROM detalle_prestamo dp " +
                         "WHERE dp.id_prestamo = ? AND dp.id_libro = l.id_libro";
        String multar =
            "INSERT INTO multas (id_prestamo, monto, motivo, pagada, dias_cubiertos, fecha_generacion) " +
            "SELECT p.id_prestamo, d.pendientes * CAST(? AS NUMERIC), " +
            "'Devolución tardía - ' || d.pendientes || ' día(s) de retraso', " +
            "FALSE, d.pendientes, CURRENT_DATE " +
            "FROM prestamos p " +
            "CROSS JOIN LATERAL (SELECT (CURRENT_DATE - p.fecha_vencimiento) - " +
            "COALESCE((SELECT SUM(m.dias_cubiertos) FROM multas m WHERE m.id_prestamo = p.id_prestamo), 0) " +
            "AS pendientes) d " +
            "WHERE p.id_prestamo = ? AND d.pendientes > 0";
        try (Connection cn = ConexionBD.getConexion()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(marcar)) {
                    ps.setInt(1, idPrestamo);
                    if (ps.executeUpdate() == 0) {
                        cn.rollback();
                        return false;
                    }
                }
                try (PreparedStatement ps = cn.prepareStatement(reponer)) {
                    ps.setInt(1, idPrestamo);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement(multar)) {
                    ps.setBigDecimal(1, tarifaDiaria);
                    ps.setInt(2, idPrestamo);
                    ps.executeUpdate();
                }
                cn.commit();
                return true;
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    public int contarPrestamosActivos(int idEstudiante) throws SQLException {
        String sql = "SELECT COUNT(*) FROM prestamos WHERE id_estudiante = ? AND estado = 'ACTIVO'";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int contarPrestamosVencidos(int idEstudiante) throws SQLException {
        String sql = "SELECT COUNT(*) FROM prestamos WHERE id_estudiante = ? " +
                     "AND estado = 'ACTIVO' AND fecha_vencimiento < CURRENT_DATE";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int contarPrestamosActivosDeLibro(int idLibro) throws SQLException {
        String sql = "SELECT COUNT(*) FROM prestamos p " +
                     "JOIN detalle_prestamo dp ON p.id_prestamo = dp.id_prestamo " +
                     "WHERE dp.id_libro = ? AND p.estado = 'ACTIVO'";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idLibro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
