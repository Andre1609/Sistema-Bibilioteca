package reportes;

import conexion.ConexionBD;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ReporteDAO {
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final int LIMITE_AUDITORIA = 1000;

    private static final String BASE_PRESTAMOS =
        "FROM prestamos p " +
        "JOIN estudiantes e ON p.id_estudiante = e.id_estudiante " +
        "JOIN detalle_prestamo dp ON p.id_prestamo = dp.id_prestamo " +
        "JOIN libros l ON dp.id_libro = l.id_libro ";

    private static final String COLUMNAS_PRESTAMO =
        "SELECT p.id_prestamo, e.nombres || ' ' || e.apellidos AS estudiante, e.codigo, l.titulo, " +
        "p.fecha_prestamo, p.fecha_vencimiento, p.estado, " +
        "CASE WHEN p.estado = 'ACTIVO' THEN GREATEST(CURRENT_DATE - p.fecha_vencimiento, 0) " +
        "ELSE 0 END AS dias_retraso ";

    @FunctionalInterface
    private interface MapeadorFila {
        Object[] mapear(ResultSet rs) throws SQLException;
    }

    public TablaReporte generar(TipoReporte tipo) throws SQLException {
        return switch (tipo) {
            case LIBROS_MAS_PRESTADOS -> ejecutar(tipo,
                "SELECT l.titulo, l.autor, c.nombre AS categoria, COUNT(dp.id_detalle) AS total " +
                "FROM detalle_prestamo dp " +
                "JOIN libros l ON dp.id_libro = l.id_libro " +
                "JOIN categorias c ON l.id_categoria = c.id_categoria " +
                "GROUP BY l.id_libro, l.titulo, l.autor, c.nombre " +
                "ORDER BY total DESC, l.titulo",
                List.of("Título", "Autor", "Categoría", "Préstamos"),
                rs -> new Object[] {
                    rs.getString("titulo"), rs.getString("autor"),
                    rs.getString("categoria"), rs.getInt("total")
                });

            case PRESTAMOS_ACTIVOS -> ejecutar(tipo,
                COLUMNAS_PRESTAMO + BASE_PRESTAMOS +
                "WHERE p.estado = 'ACTIVO' ORDER BY p.fecha_vencimiento, p.id_prestamo",
                List.of("ID", "Estudiante", "Código", "Libro",
                        "Fecha préstamo", "Fecha vencimiento", "Días de retraso"),
                ReporteDAO::filaPrestamo);

            case PRESTAMOS_VENCIDOS -> ejecutar(tipo,
                COLUMNAS_PRESTAMO + BASE_PRESTAMOS +
                "WHERE p.estado = 'ACTIVO' AND p.fecha_vencimiento < CURRENT_DATE " +
                "ORDER BY p.fecha_vencimiento, p.id_prestamo",
                List.of("ID", "Estudiante", "Código", "Libro",
                        "Fecha préstamo", "Fecha vencimiento", "Días de retraso"),
                ReporteDAO::filaPrestamo);

            case MULTAS_PENDIENTES -> ejecutar(tipo,
                "SELECT m.id_multa, e.nombres || ' ' || e.apellidos AS estudiante, e.codigo, " +
                "l.titulo, p.fecha_vencimiento, m.dias_cubiertos, m.monto, m.fecha_generacion " +
                "FROM multas m " +
                "JOIN prestamos p ON m.id_prestamo = p.id_prestamo " +
                "JOIN estudiantes e ON p.id_estudiante = e.id_estudiante " +
                "LEFT JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo " +
                "LEFT JOIN libros l ON dp.id_libro = l.id_libro " +
                "WHERE COALESCE(m.pagada, FALSE) = FALSE ORDER BY p.fecha_vencimiento, m.id_multa",
                List.of("ID multa", "Estudiante", "Código", "Libro",
                        "Fecha vencimiento", "Días", "Monto (S/)", "Generada"),
                rs -> new Object[] {
                    rs.getInt("id_multa"), rs.getString("estudiante"), rs.getString("codigo"),
                    rs.getString("titulo"), fecha(rs.getDate("fecha_vencimiento")),
                    rs.getInt("dias_cubiertos"), rs.getBigDecimal("monto"),
                    fecha(rs.getDate("fecha_generacion"))
                });

            case HISTORIAL_GENERAL -> ejecutar(tipo,
                COLUMNAS_PRESTAMO + BASE_PRESTAMOS +
                "ORDER BY p.fecha_prestamo DESC, p.id_prestamo DESC",
                List.of("ID", "Estudiante", "Código", "Libro",
                        "Fecha préstamo", "Fecha vencimiento", "Estado"),
                rs -> new Object[] {
                    rs.getInt("id_prestamo"), rs.getString("estudiante"), rs.getString("codigo"),
                    rs.getString("titulo"), fecha(rs.getDate("fecha_prestamo")),
                    fecha(rs.getDate("fecha_vencimiento")), rs.getString("estado")
                });

            case AUDITORIA -> ejecutar(tipo,
                "SELECT fecha_hora, usuario, COALESCE(rol, '—') AS rol, accion, " +
                "COALESCE(detalle, '') AS detalle FROM auditoria " +
                "ORDER BY fecha_hora DESC, id_auditoria DESC LIMIT " + LIMITE_AUDITORIA,
                List.of("Fecha y hora", "Usuario", "Rol", "Acción", "Detalle"),
                rs -> new Object[] {
                    fechaHora(rs.getTimestamp("fecha_hora")), rs.getString("usuario"),
                    rs.getString("rol"), rs.getString("accion"), rs.getString("detalle")
                });
        };
    }

    private TablaReporte ejecutar(TipoReporte tipo, String sql, List<String> columnas,
                                  MapeadorFila mapeador) throws SQLException {
        List<Object[]> filas = new ArrayList<>();
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(mapeador.mapear(rs));
            }
        }
        return new TablaReporte(tipo.getTitulo(), columnas, filas);
    }

    private static Object[] filaPrestamo(ResultSet rs) throws SQLException {
        return new Object[] {
            rs.getInt("id_prestamo"), rs.getString("estudiante"), rs.getString("codigo"),
            rs.getString("titulo"), fecha(rs.getDate("fecha_prestamo")),
            fecha(rs.getDate("fecha_vencimiento")), rs.getInt("dias_retraso")
        };
    }

    private static String fecha(Date fecha) {
        return fecha == null ? "" : fecha.toLocalDate().format(FORMATO);
    }

    private static String fechaHora(Timestamp marca) {
        return marca == null ? "" : marca.toLocalDateTime().format(FORMATO_HORA);
    }
}
