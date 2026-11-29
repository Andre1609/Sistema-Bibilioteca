package estructuras;
import modelo.Libro;
import modelo.Prestamo;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Stack;


public class EstructurasDatos {

    private ArrayList<Libro> catalogoLibros;

    private LinkedList<String> historialNavegacion;

    private Stack<String> pilaOperaciones;

    private Queue<Prestamo> colaPrestamos;

    public EstructurasDatos() {
        catalogoLibros      = new ArrayList<>();
        historialNavegacion = new LinkedList<>();
        pilaOperaciones     = new Stack<>();
        colaPrestamos       = new LinkedList<>();
    }

    public void agregarLibroCatalogo(Libro libro) {
        catalogoLibros.add(libro);
    }

    public ArrayList<Libro> buscarEnCatalogo(String titulo) {
        ArrayList<Libro> resultado = new ArrayList<>();
        for (Libro l : catalogoLibros) {
            if (l.getTitulo().toLowerCase().contains(titulo.toLowerCase())) {
                resultado.add(l);
            }
        }
        return resultado;
    }

    public void ordenarCatalogoPorTitulo() {
        int n = catalogoLibros.size();
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < n - i - 1; j++) {
                if (catalogoLibros.get(j).getTitulo()
                        .compareToIgnoreCase(catalogoLibros.get(j + 1).getTitulo()) > 0) {
                    Libro temp = catalogoLibros.get(j);
                    catalogoLibros.set(j, catalogoLibros.get(j + 1));
                    catalogoLibros.set(j + 1, temp);
                }
            }
        }
    }

    public ArrayList<Libro> getCatalogo() {
        return catalogoLibros;
    }

    public void registrarNavegacion(String modulo) {
        historialNavegacion.addLast(modulo);
        if (historialNavegacion.size() > 10) {
            historialNavegacion.removeFirst();
        }
    }

    public String ultimoModuloVisitado() {
        if (!historialNavegacion.isEmpty()) {
            return historialNavegacion.getLast();
        }
        return "Ninguno";
    }

    public LinkedList<String> getHistorialNavegacion() {
        return historialNavegacion;
    }

    public void registrarOperacion(String operacion) {
        pilaOperaciones.push(operacion);
    }

    public String ultimaOperacion() {
        if (!pilaOperaciones.isEmpty()) {
            return pilaOperaciones.peek();
        }
        return "Sin operaciones";
    }

    public String deshacerOperacion() {
        if (!pilaOperaciones.isEmpty()) {
            return pilaOperaciones.pop();
        }
        return "No hay operaciones para deshacer";
    }

    public Stack<String> getPilaOperaciones() {
        return pilaOperaciones;
    }

    public void encolarPrestamo(Prestamo prestamo) {
        colaPrestamos.offer(prestamo);
    }

    public Prestamo procesarPrestamo() {
        return colaPrestamos.poll();
    }

    public Prestamo verSiguientePrestamo() {
        return colaPrestamos.peek();
    }

    public int cantidadEnCola() {
        return colaPrestamos.size();
    }

    public boolean colaVacia() {
        return colaPrestamos.isEmpty();
    }
}
