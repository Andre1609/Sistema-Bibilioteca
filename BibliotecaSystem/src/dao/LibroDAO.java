package dao;

import conexion.ConexionBD;
import modelo.Libro;

import java.sql.*;
import java.util.ArrayList;

public class LibroDAO {

    public ArrayList<Libro> listarLibros() {
        ArrayList<Libro> lista = new ArrayList<>();
        String sql = "SELECT l.id_libro, l.titulo, l.autor, l.isbn, l.editorial, " +
                     "l.anio_publicacion, l.stock_total, l.stock_disponible, " +
                     "l.id_categoria, c.nombre AS categoria, l.estado " +
                     "FROM libros l " +
                     "JOIN categorias c ON l.id_categoria = c.id_categoria " +
                     "WHERE l.estado = TRUE ORDER BY l.titulo";
        try (Connection cn = ConexionBD.getConexion()) {
            PreparedStatement ps = cn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Libro l = new Libro(
                    rs.getInt("id_libro"),
                    rs.getString("titulo"),
                    rs.getString("autor"),
                    rs.getString("isbn"),
                    rs.getString("editorial"),
                    rs.getInt("anio_publicacion"),
                    rs.getInt("stock_total"),
                    rs.getInt("stock_disponible"),
                    rs.getInt("id_categoria"),
                    rs.getString("categoria"),
                    rs.getBoolean("estado")
                );
                lista.add(l);
            }
        } catch (Exception e) {
            System.out.println("Error al listar libros: " + e.getMessage());
        }
        return lista;
    }

    public boolean registrarLibro(Libro libro) {
        String sql = "INSERT INTO libros (titulo, autor, isbn, editorial, " +
                     "anio_publicacion, stock_total, stock_disponible, id_categoria, estado) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, TRUE)";
        try (Connection cn = ConexionBD.getConexion()) {
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, libro.getTitulo());
            ps.setString(2, libro.getAutor());
            ps.setString(3, libro.getIsbn());
            ps.setString(4, libro.getEditorial());
            ps.setInt(5, libro.getAnioPublicacion());
            ps.setInt(6, libro.getStockTotal());
            ps.setInt(7, libro.getStockDisponible());
            ps.setInt(8, libro.getIdCategoria());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error al registrar libro: " + e.getMessage());
            return false;
        }
    }

    public boolean eliminarLibro(int idLibro) {
        String sql = "UPDATE libros SET estado = FALSE WHERE id_libro = ?";
        try (Connection cn = ConexionBD.getConexion()) {
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setInt(1, idLibro);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error al eliminar libro: " + e.getMessage());
            return false;
        }
    }

    public ArrayList<Libro> buscarLibros(String criterio) {
        ArrayList<Libro> lista = new ArrayList<>();
        String sql = "SELECT l.id_libro, l.titulo, l.autor, l.isbn, l.editorial, " +
                     "l.anio_publicacion, l.stock_total, l.stock_disponible, " +
                     "l.id_categoria, c.nombre AS categoria, l.estado " +
                     "FROM libros l " +
                     "JOIN categorias c ON l.id_categoria = c.id_categoria " +
                     "WHERE l.estado = TRUE AND " +
                     "(LOWER(' ' || l.titulo) LIKE ? OR LOWER(' ' || l.autor) LIKE ?) " +
                     "ORDER BY l.titulo";
        try (Connection cn = ConexionBD.getConexion()) {
            PreparedStatement ps = cn.prepareStatement(sql);
            String busqueda = "% " + criterio.trim().toLowerCase() + "%";
            ps.setString(1, busqueda);
            ps.setString(2, busqueda);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                lista.add(new Libro(
                    rs.getInt("id_libro"),
                    rs.getString("titulo"),
                    rs.getString("autor"),
                    rs.getString("isbn"),
                    rs.getString("editorial"),
                    rs.getInt("anio_publicacion"),
                    rs.getInt("stock_total"),
                    rs.getInt("stock_disponible"),
                    rs.getInt("id_categoria"),
                    rs.getString("categoria"),
                    rs.getBoolean("estado")
                ));
            }
        } catch (Exception e) {
            System.out.println("Error al buscar libros: " + e.getMessage());
        }
        return lista;
    }
    public boolean existeIsbn(String isbn, int excluirIdLibro) throws SQLException {
        String sql = "SELECT 1 FROM libros " +
                     "WHERE UPPER(REPLACE(REPLACE(isbn, '-', ''), ' ', '')) = ? AND id_libro <> ?";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, isbn.replace("-", "").replace(" ", "").toUpperCase());
            ps.setInt(2, excluirIdLibro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean actualizarConservandoStock(Libro libro) throws SQLException {
        String sql = "UPDATE libros SET titulo = ?, autor = ?, isbn = ?, editorial = ?, " +
                     "anio_publicacion = ?, " +
                     "stock_disponible = stock_disponible + (? - stock_total), " +
                     "stock_total = ?, id_categoria = ? " +
                     "WHERE id_libro = ? AND stock_disponible + (? - stock_total) >= 0";
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, libro.getTitulo());
            ps.setString(2, libro.getAutor());
            ps.setString(3, libro.getIsbn());
            ps.setString(4, libro.getEditorial());
            ps.setInt(5, libro.getAnioPublicacion());
            ps.setInt(6, libro.getStockTotal());
            ps.setInt(7, libro.getStockTotal());
            ps.setInt(8, libro.getIdCategoria());
            ps.setInt(9, libro.getIdLibro());
            ps.setInt(10, libro.getStockTotal());
            return ps.executeUpdate() > 0;
        }
    }
}
