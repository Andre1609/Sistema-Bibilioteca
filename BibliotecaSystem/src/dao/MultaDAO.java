package dao;

import conexion.ConexionBD;
import modelo.MultaDetalle;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MultaDAO {

    public record Cobertura(int diasCubiertos, boolean pendientes) {
    }

    public Map<Integer, Cobertura> coberturaPorPrestamo() throws SQLException {
        Map<Integer, Cobertura> mapa = new HashMap<>();
        String sql = "SELECT id_prestamo, SUM(dias_cubiertos) AS cubiertos, " +
                     "BOOL_OR(COALESCE(pagada, FALSE) = FALSE) AS pendientes " +
                     "FROM multas GROUP BY id_prestamo";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mapa.put(rs.getInt("id_prestamo"),
                    new Cobertura(rs.getInt("cubiertos"), rs.getBoolean("pendientes")));
            }
        }
        return mapa;
    }

    public List<MultaDetalle> listarDetalle() throws SQLException {
        List<MultaDetalle> lista = new ArrayList<>();
        String sql = "SELECT m.id_multa, e.nombres || ' ' || e.apellidos AS estudiante, e.codigo, " +
                     "p.fecha_vencimiento, m.dias_cubiertos, m.monto, m.fecha_generacion, " +
                     "m.fecha_pago, COALESCE(m.pagada, FALSE) AS pagada " +
                     "FROM multas m " +
                     "JOIN prestamos p ON m.id_prestamo = p.id_prestamo " +
                     "JOIN estudiantes e ON p.id_estudiante = e.id_estudiante " +
                     "ORDER BY pagada ASC, m.id_multa DESC";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new MultaDetalle(
                    rs.getInt("id_multa"),
                    rs.getString("estudiante"),
                    rs.getString("codigo"),
                    rs.getDate("fecha_vencimiento").toLocalDate(),
                    rs.getInt("dias_cubiertos"),
                    rs.getBigDecimal("monto"),
                    fecha(rs.getDate("fecha_generacion")),
                    fecha(rs.getDate("fecha_pago")),
                    rs.getBoolean("pagada")
                ));
            }
        }
        return lista;
    }

    public BigDecimal generarPendiente(int idPrestamo, BigDecimal tarifaDiaria) throws SQLException {
        String bloquear = "SELECT 1 FROM prestamos WHERE id_prestamo = ? FOR UPDATE";
        String insertar =
            "INSERT INTO multas (id_prestamo, monto, motivo, pagada, dias_cubiertos, fecha_generacion) " +
            "SELECT p.id_prestamo, d.pendientes * CAST(? AS NUMERIC), " +
            "'Retraso sin devolver - ' || d.pendientes || ' día(s)', FALSE, d.pendientes, CURRENT_DATE " +
            "FROM prestamos p " +
            "CROSS JOIN LATERAL (SELECT (CURRENT_DATE - p.fecha_vencimiento) - " +
            "COALESCE((SELECT SUM(m.dias_cubiertos) FROM multas m WHERE m.id_prestamo = p.id_prestamo), 0) " +
            "AS pendientes) d " +
            "WHERE p.id_prestamo = ? AND p.estado = 'ACTIVO' AND d.pendientes > 0 " +
            "RETURNING monto";
        try (Connection cn = ConexionBD.getConexion()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(bloquear)) {
                    ps.setInt(1, idPrestamo);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            cn.rollback();
                            return null;
                        }
                    }
                }
                BigDecimal monto = null;
                try (PreparedStatement ps = cn.prepareStatement(insertar)) {
                    ps.setBigDecimal(1, tarifaDiaria);
                    ps.setInt(2, idPrestamo);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            monto = rs.getBigDecimal(1);
                        }
                    }
                }
                cn.commit();
                return monto;
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    public boolean pagarSiPendiente(int idMulta) throws SQLException {
        String sql = "UPDATE multas SET pagada = TRUE, fecha_pago = CURRENT_DATE " +
                     "WHERE id_multa = ? AND COALESCE(pagada, FALSE) = FALSE";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idMulta);
            return ps.executeUpdate() > 0;
        }
    }

    public int contarMultasPendientes(int idEstudiante) throws SQLException {
        String sql = "SELECT COUNT(*) FROM multas m " +
                     "JOIN prestamos p ON m.id_prestamo = p.id_prestamo " +
                     "WHERE p.id_estudiante = ? AND COALESCE(m.pagada, FALSE) = FALSE";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public BigDecimal montoPendientePorPrestamo(int idPrestamo) throws SQLException {
        String sql = "SELECT SUM(monto) FROM multas " +
                     "WHERE id_prestamo = ? AND COALESCE(pagada, FALSE) = FALSE";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idPrestamo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : null;
            }
        }
    }

    private static java.time.LocalDate fecha(Date fecha) {
        return fecha == null ? null : fecha.toLocalDate();
    }
}
