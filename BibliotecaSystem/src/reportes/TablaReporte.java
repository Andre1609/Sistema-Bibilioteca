package reportes;

import java.util.List;

public record TablaReporte(String titulo, List<String> columnas, List<Object[]> filas) {

    public TablaReporte {
        columnas = List.copyOf(columnas);
        filas = List.copyOf(filas);
    }
}
