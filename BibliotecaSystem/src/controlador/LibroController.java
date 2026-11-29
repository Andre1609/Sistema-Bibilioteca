package controlador;

import dao.CategoriaDAO;
import dao.LibroDAO;
import dao.PrestamoDAO;
import estructuras.EstructurasDatos;
import modelo.Categoria;
import modelo.Libro;
import util.SesionActual;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import servicios.AuditoriaService;
public class LibroController {
    private static final Logger LOGGER = Logger.getLogger(LibroController.class.getName());
    private static final int ANIO_MINIMO = 1000;
    private static final int STOCK_MAXIMO = 10000;
    private static final String SIN_PERMISO =
        "Solo un administrador puede modificar el catálogo de libros.";
    private static final String ERROR_BD =
        "No se pudo completar la operación.\nVerifique la conexión con la base de datos.";

    public record DatosLibro(String titulo, String autor, String isbn, String editorial,
                             String anio, String stock, Categoria categoria) {
    }

    private final LibroDAO libroDAO = new LibroDAO();
    private final CategoriaDAO categoriaDAO = new CategoriaDAO();
    private final PrestamoDAO prestamoDAO = new PrestamoDAO();

    public boolean puedeModificar() {
        return SesionActual.esAdministrador();
    }

    public List<Categoria> listarCategorias() {
        return categoriaDAO.listarCategorias();
    }

    public List<Libro> listar() {
        return ordenarPorTitulo(libroDAO.listarLibros());
    }

    public List<Libro> buscar(String criterio) {
        String texto = criterio == null ? "" : criterio.trim();
        return texto.isEmpty() ? listar() : ordenarPorTitulo(libroDAO.buscarLibros(texto));
    }

    public Resultado<Void> registrar(DatosLibro datos) {
        if (!puedeModificar()) {
            return Resultado.error(SIN_PERMISO);
        }
        Libro libro = new Libro();
        String error = validar(datos, libro);
        if (error != null) {
            return Resultado.error(error);
        }
        try {
            if (libro.getIsbn() != null && libroDAO.existeIsbn(libro.getIsbn(), -1)) {
                return Resultado.error("Ya existe un libro registrado con ese ISBN.");
            }
            libro.setStockDisponible(libro.getStockTotal());
            if (!libroDAO.registrarLibro(libro)) {
                return Resultado.error("No se pudo registrar el libro.");
            }
            AuditoriaService.registrar("REGISTRAR LIBRO: " + libro.getTitulo());
            return Resultado.exito("Libro registrado correctamente.", null);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar el libro.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    public Resultado<Void> editar(int idLibro, DatosLibro datos) {
        if (!puedeModificar()) {
            return Resultado.error(SIN_PERMISO);
        }
        if (idLibro <= 0) {
            return Resultado.error("Seleccione un libro de la tabla.");
        }
        Libro libro = new Libro();
        String error = validar(datos, libro);
        if (error != null) {
            return Resultado.error(error);
        }
        libro.setIdLibro(idLibro);
        try {
            if (libro.getIsbn() != null && libroDAO.existeIsbn(libro.getIsbn(), idLibro)) {
                return Resultado.error("Ya existe otro libro registrado con ese ISBN.");
            }
            if (!libroDAO.actualizarConservandoStock(libro)) {
                return Resultado.error("No se pudo actualizar el libro.\n"
                    + "El stock total no puede ser menor que los ejemplares que están prestados.");
            }
            AuditoriaService.registrar("ACTUALIZAR LIBRO ID: " + idLibro);
            return Resultado.exito("Libro actualizado correctamente.", null);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo actualizar el libro.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    public Resultado<Void> eliminar(int idLibro) {
        if (!puedeModificar()) {
            return Resultado.error(SIN_PERMISO);
        }
        if (idLibro <= 0) {
            return Resultado.error("Seleccione un libro de la tabla.");
        }
        try {
            int prestados = prestamoDAO.contarPrestamosActivosDeLibro(idLibro);
            if (prestados > 0) {
                return Resultado.error("El libro tiene " + prestados + " préstamo(s) activo(s).\n"
                    + "Registre las devoluciones antes de eliminarlo.");
            }
            if (!libroDAO.eliminarLibro(idLibro)) {
                return Resultado.error("No se pudo eliminar el libro.");
            }
            AuditoriaService.registrar("ELIMINAR LIBRO ID: " + idLibro);
            return Resultado.exito("Libro eliminado correctamente.", null);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo eliminar el libro.", e);
            return Resultado.error(ERROR_BD);
        }
    }

    private List<Libro> ordenarPorTitulo(List<Libro> libros) {
        EstructurasDatos estructuras = SesionActual.getEstructuras();
        estructuras.getCatalogo().clear();
        for (Libro libro : libros) {
            estructuras.agregarLibroCatalogo(libro);
        }
        estructuras.ordenarCatalogoPorTitulo();
        return new ArrayList<>(estructuras.getCatalogo());
    }

    private String validar(DatosLibro datos, Libro libro) {
        String titulo = limpiar(datos.titulo());
        String autor = limpiar(datos.autor());
        String isbn = limpiar(datos.isbn());
        String editorial = limpiar(datos.editorial());
        if (titulo.isEmpty()) {
            return "El título es obligatorio.";
        }
        if (titulo.length() > 150) {
            return "El título no puede superar los 150 caracteres.";
        }
        if (autor.isEmpty()) {
            return "El autor es obligatorio.";
        }
        if (autor.length() > 120) {
            return "El autor no puede superar los 120 caracteres.";
        }
        if (isbn.length() > 20) {
            return "El ISBN no puede superar los 20 caracteres.";
        }
        if (editorial.length() > 100) {
            return "La editorial no puede superar los 100 caracteres.";
        }
        int anio;
        try {
            anio = Integer.parseInt(limpiar(datos.anio()));
        } catch (NumberFormatException e) {
            return "El año de publicación debe ser un número.";
        }
        int anioMaximo = LocalDate.now().getYear() + 1;
        if (anio < ANIO_MINIMO || anio > anioMaximo) {
            return "El año de publicación debe estar entre " + ANIO_MINIMO + " y " + anioMaximo + ".";
        }
        int stock;
        try {
            stock = Integer.parseInt(limpiar(datos.stock()));
        } catch (NumberFormatException e) {
            return "El stock debe ser un número entero.";
        }
        if (stock < 1 || stock > STOCK_MAXIMO) {
            return "El stock debe estar entre 1 y " + STOCK_MAXIMO + ".";
        }
        if (datos.categoria() == null) {
            return "Seleccione una categoría.";
        }
        libro.setTitulo(titulo);
        libro.setAutor(autor);
        libro.setIsbn(isbn.isEmpty() ? null : isbn);
        libro.setEditorial(editorial.isEmpty() ? null : editorial);
        libro.setAnioPublicacion(anio);
        libro.setStockTotal(stock);
        libro.setIdCategoria(datos.categoria().getIdCategoria());
        return null;
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
