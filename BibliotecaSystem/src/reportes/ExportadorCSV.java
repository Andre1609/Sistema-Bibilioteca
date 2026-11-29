package reportes;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public final class ExportadorCSV {
    private static final String SEPARADOR = ";";
    private static final String SALTO = "\r\n";
    private static final String BOM = "\uFEFF";

    private ExportadorCSV() {
    }

    public static void exportar(TablaReporte tabla, Path destino) throws IOException {
        try (BufferedWriter escritor = Files.newBufferedWriter(destino, StandardCharsets.UTF_8)) {
            escritor.write(BOM);
            escritor.write(unir(tabla.columnas()));
            escritor.write(SALTO);
            for (Object[] fila : tabla.filas()) {
                escritor.write(unir(Arrays.asList(fila)));
                escritor.write(SALTO);
            }
        }
    }

    private static String unir(List<?> valores) {
        return valores.stream().map(ExportadorCSV::escapar).collect(Collectors.joining(SEPARADOR));
    }

    private static String escapar(Object valor) {
        String texto = valor == null ? "" : valor.toString();
        if (valor instanceof String && !texto.isEmpty() && "=+-@".indexOf(texto.charAt(0)) >= 0) {
            texto = "'" + texto;
        }
        boolean requiereComillas = texto.contains(SEPARADOR) || texto.contains("\"")
            || texto.contains("\n") || texto.contains("\r");
        return requiereComillas ? "\"" + texto.replace("\"", "\"\"") + "\"" : texto;
    }
}
