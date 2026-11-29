package reportes;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

public final class ExportadorPDF {
    private static final double ANCHO_PAGINA = 841.89;
    private static final double ALTO_PAGINA = 595.28;
    private static final double MARGEN_X = 36;
    private static final double MARGEN_SUPERIOR = 40;
    private static final double MARGEN_INFERIOR = 46;
    private static final double TAMANO_TEXTO = 8;
    private static final double INTERLINEA = 10;
    private static final double RELLENO_X = 5;
    private static final double RELLENO_Y = 4;
    private static final double MIN_COLUMNA = 48;
    private static final double MAX_COLUMNA = 280;
    private static final int MAX_LINEAS = 4;
    private static final double INICIO_TABLA_PRIMERA = ALTO_PAGINA - MARGEN_SUPERIOR - 56;
    private static final double INICIO_TABLA_OTRAS = ALTO_PAGINA - MARGEN_SUPERIOR - 18;
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FECHA_PDF = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private static final double[] AZUL = {17 / 255.0, 29 / 255.0, 49 / 255.0};
    private static final double[] TINTA = {22 / 255.0, 36 / 255.0, 58 / 255.0};
    private static final double[] GRIS = {86 / 255.0, 101 / 255.0, 121 / 255.0};
    private static final double[] AMBAR = {224 / 255.0, 180 / 255.0, 79 / 255.0};
    private static final double[] BORDE = {226 / 255.0, 229 / 255.0, 233 / 255.0};
    private static final double[] CEBRA = {244 / 255.0, 242 / 255.0, 237 / 255.0};
    private static final double[] BLANCO = {1, 1, 1};

    private static final int[] HELVETICA = {
        278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
        1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
        333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
        556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584
    };

    private static final int[] HELVETICA_NEGRITA = {
        278, 333, 474, 556, 556, 889, 722, 238, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 333, 333, 584, 584, 584, 611,
        975, 722, 722, 722, 722, 667, 611, 778, 722, 278, 556, 722, 611, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 333, 278, 333, 584, 556,
        333, 556, 611, 556, 611, 556, 333, 611, 611, 278, 278, 556, 278, 889, 611, 611,
        611, 611, 389, 556, 333, 611, 556, 778, 556, 556, 500, 389, 280, 389, 584
    };

    private ExportadorPDF() {
    }

    private static final class FilaCalculada {
        final List<List<String>> celdas;
        final double alto;

        FilaCalculada(List<List<String>> celdas, double alto) {
            this.celdas = celdas;
            this.alto = alto;
        }
    }

    private static final class Pagina {
        final boolean primera;
        final List<FilaCalculada> filas = new ArrayList<>();

        Pagina(boolean primera) {
            this.primera = primera;
        }
    }

    public static void exportar(TablaReporte tabla, Path destino, String generadoPor) throws IOException {
        int columnas = tabla.columnas().size();
        if (columnas == 0) {
            throw new IllegalArgumentException("El reporte no tiene columnas.");
        }
        boolean[] numerica = detectarNumericas(tabla, columnas);
        String[][] textos = convertirATexto(tabla, columnas);
        double[] anchos = calcularAnchos(tabla, textos, columnas);

        List<List<String>> cabecera = new ArrayList<>();
        int lineasCabecera = 1;
        for (int c = 0; c < columnas; c++) {
            List<String> lineas = envolver(limpiar(tabla.columnas().get(c)), anchos[c] - 2 * RELLENO_X, true);
            cabecera.add(lineas);
            lineasCabecera = Math.max(lineasCabecera, lineas.size());
        }
        double altoCabecera = lineasCabecera * INTERLINEA + 2 * RELLENO_Y;

        List<Pagina> paginas = paginar(textos, anchos, columnas, altoCabecera);
        String subtitulo = construirSubtitulo(tabla.filas().size(), generadoPor);

        List<byte[]> contenidos = new ArrayList<>();
        for (int i = 0; i < paginas.size(); i++) {
            String contenido = dibujarPagina(tabla, paginas.get(i), i + 1, paginas.size(), anchos,
                cabecera, altoCabecera, numerica, subtitulo, tabla.filas().isEmpty());
            contenidos.add(contenido.getBytes(WIN_ANSI));
        }
        Files.write(destino, ensamblar(contenidos, tabla.titulo()));
    }

    private static boolean[] detectarNumericas(TablaReporte tabla, int columnas) {
        boolean[] numerica = new boolean[columnas];
        for (int c = 0; c < columnas; c++) {
            boolean alguno = false;
            boolean todos = true;
            for (Object[] fila : tabla.filas()) {
                Object valor = c < fila.length ? fila[c] : null;
                if (valor == null) {
                    continue;
                }
                alguno = true;
                if (!(valor instanceof Number)) {
                    todos = false;
                    break;
                }
            }
            numerica[c] = alguno && todos;
        }
        return numerica;
    }

    private static String[][] convertirATexto(TablaReporte tabla, int columnas) {
        String[][] textos = new String[tabla.filas().size()][columnas];
        for (int r = 0; r < textos.length; r++) {
            Object[] fila = tabla.filas().get(r);
            for (int c = 0; c < columnas; c++) {
                textos[r][c] = limpiar(formatear(c < fila.length ? fila[c] : null));
            }
        }
        return textos;
    }

    private static String formatear(Object valor) {
        if (valor == null) {
            return "";
        }
        if (valor instanceof BigDecimal decimal) {
            return decimal.setScale(2, RoundingMode.HALF_UP).toPlainString();
        }
        if (valor instanceof Double || valor instanceof Float) {
            return String.format(Locale.US, "%.2f", ((Number) valor).doubleValue());
        }
        return valor.toString();
    }

    private static String limpiar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replaceAll("[\\p{Cntrl}\\s]+", " ").trim();
    }

    private static double[] calcularAnchos(TablaReporte tabla, String[][] textos, int columnas) {
        double disponible = ANCHO_PAGINA - 2 * MARGEN_X;
        double[] ideal = new double[columnas];
        for (int c = 0; c < columnas; c++) {
            double maximo = anchoTexto(limpiar(tabla.columnas().get(c)), true);
            for (String[] fila : textos) {
                maximo = Math.max(maximo, anchoTexto(fila[c], false));
            }
            ideal[c] = Math.min(MAX_COLUMNA, maximo) + 2 * RELLENO_X;
        }
        double total = suma(ideal);
        double[] anchos = new double[columnas];
        if (total <= disponible) {
            for (int c = 0; c < columnas; c++) {
                anchos[c] = ideal[c] * disponible / total;
            }
            return anchos;
        }
        double[] minimo = new double[columnas];
        for (int c = 0; c < columnas; c++) {
            minimo[c] = Math.min(ideal[c], MIN_COLUMNA);
        }
        double sumaMinimo = suma(minimo);
        for (int c = 0; c < columnas; c++) {
            if (sumaMinimo >= disponible) {
                anchos[c] = minimo[c] * disponible / sumaMinimo;
            } else {
                anchos[c] = minimo[c] + (ideal[c] - minimo[c]) * (disponible - sumaMinimo) / (total - sumaMinimo);
            }
        }
        return anchos;
    }

    private static double suma(double[] valores) {
        double total = 0;
        for (double valor : valores) {
            total += valor;
        }
        return total;
    }

    private static List<Pagina> paginar(String[][] textos, double[] anchos, int columnas, double altoCabecera) {
        List<Pagina> paginas = new ArrayList<>();
        Pagina actual = new Pagina(true);
        double y = INICIO_TABLA_PRIMERA - altoCabecera;
        if (textos.length == 0) {
            paginas.add(actual);
            return paginas;
        }
        for (String[] fila : textos) {
            FilaCalculada calculada = calcularFila(fila, anchos, columnas);
            if (y - calculada.alto < MARGEN_INFERIOR && !actual.filas.isEmpty()) {
                paginas.add(actual);
                actual = new Pagina(false);
                y = INICIO_TABLA_OTRAS - altoCabecera;
            }
            actual.filas.add(calculada);
            y -= calculada.alto;
        }
        paginas.add(actual);
        return paginas;
    }

    private static FilaCalculada calcularFila(String[] fila, double[] anchos, int columnas) {
        List<List<String>> celdas = new ArrayList<>();
        int maximoLineas = 1;
        for (int c = 0; c < columnas; c++) {
            List<String> lineas = envolver(fila[c], anchos[c] - 2 * RELLENO_X, false);
            celdas.add(lineas);
            maximoLineas = Math.max(maximoLineas, lineas.size());
        }
        return new FilaCalculada(celdas, maximoLineas * INTERLINEA + 2 * RELLENO_Y);
    }

    private static String construirSubtitulo(int registros, String generadoPor) {
        String autor = generadoPor == null || generadoPor.isBlank() ? "" : " por " + limpiar(generadoPor);
        return "Sistema de Biblioteca UTP  ·  Generado el " + LocalDateTime.now().format(FECHA_HORA)
            + autor + "  ·  " + registros + " registro(s)";
    }

    private static String dibujarPagina(TablaReporte tabla, Pagina pagina, int numero, int total,
                                        double[] anchos, List<List<String>> cabecera, double altoCabecera,
                                        boolean[] numerica, String subtitulo, boolean vacio) {
        StringBuilder c = new StringBuilder();
        double anchoTabla = suma(anchos);
        double inicioTabla;
        if (pagina.primera) {
            double superior = ALTO_PAGINA - MARGEN_SUPERIOR;
            texto(c, true, 16, MARGEN_X, superior - 14, limpiar(tabla.titulo()), AZUL);
            texto(c, false, 8.5, MARGEN_X, superior - 29, subtitulo, GRIS);
            rectangulo(c, MARGEN_X, superior - 40, 48, 2.5, AMBAR);
            inicioTabla = INICIO_TABLA_PRIMERA;
        } else {
            texto(c, false, 8, MARGEN_X, ALTO_PAGINA - MARGEN_SUPERIOR - 6,
                limpiar(tabla.titulo()) + " (continuación)", GRIS);
            inicioTabla = INICIO_TABLA_OTRAS;
        }

        rectangulo(c, MARGEN_X, inicioTabla - altoCabecera, anchoTabla, altoCabecera, AZUL);
        double x = MARGEN_X;
        for (int col = 0; col < anchos.length; col++) {
            escribirCelda(c, cabecera.get(col), x, inicioTabla, anchos[col], true, numerica[col], BLANCO);
            x += anchos[col];
        }

        double y = inicioTabla - altoCabecera;
        if (vacio) {
            texto(c, false, TAMANO_TEXTO, MARGEN_X + RELLENO_X, y - RELLENO_Y - 7.2,
                "No hay registros para mostrar.", GRIS);
        }
        int indice = 0;
        for (FilaCalculada fila : pagina.filas) {
            if (indice % 2 == 1) {
                rectangulo(c, MARGEN_X, y - fila.alto, anchoTabla, fila.alto, CEBRA);
            }
            double celdaX = MARGEN_X;
            for (int col = 0; col < anchos.length; col++) {
                escribirCelda(c, fila.celdas.get(col), celdaX, y, anchos[col], false, numerica[col], TINTA);
                celdaX += anchos[col];
            }
            rectangulo(c, MARGEN_X, y - fila.alto, anchoTabla, 0.4, BORDE);
            y -= fila.alto;
            indice++;
        }

        rectangulo(c, MARGEN_X, 34, ANCHO_PAGINA - 2 * MARGEN_X, 0.4, BORDE);
        texto(c, false, 7.5, MARGEN_X, 22, "UTP  ·  Sistema de Biblioteca", GRIS);
        String paginaTexto = "Página " + numero + " de " + total;
        texto(c, false, 7.5, ANCHO_PAGINA - MARGEN_X - anchoTexto(paginaTexto, 7.5, false), 22, paginaTexto, GRIS);
        return c.toString();
    }

    private static void escribirCelda(StringBuilder c, List<String> lineas, double x, double superior,
                                      double ancho, boolean negrita, boolean derecha, double[] color) {
        for (int i = 0; i < lineas.size(); i++) {
            String linea = lineas.get(i);
            double base = superior - RELLENO_Y - i * INTERLINEA - 7.2;
            double posicion = derecha
                ? x + ancho - RELLENO_X - anchoTexto(linea, TAMANO_TEXTO, negrita)
                : x + RELLENO_X;
            texto(c, negrita, TAMANO_TEXTO, posicion, base, linea, color);
        }
    }

    private static void texto(StringBuilder c, boolean negrita, double tamano, double x, double y,
                              String contenido, double[] color) {
        if (contenido.isEmpty()) {
            return;
        }
        c.append(color(color)).append(" rg\nBT /").append(negrita ? "F2 " : "F1 ")
            .append(numero(tamano)).append(" Tf 1 0 0 1 ").append(numero(x)).append(' ')
            .append(numero(y)).append(" Tm (").append(escapar(contenido)).append(") Tj ET\n");
    }

    private static void rectangulo(StringBuilder c, double x, double y, double ancho, double alto, double[] color) {
        c.append(color(color)).append(" rg\n").append(numero(x)).append(' ').append(numero(y)).append(' ')
            .append(numero(ancho)).append(' ').append(numero(alto)).append(" re f\n");
    }

    private static String color(double[] rgb) {
        return String.format(Locale.US, "%.3f %.3f %.3f", rgb[0], rgb[1], rgb[2]);
    }

    private static String numero(double valor) {
        return String.format(Locale.US, "%.2f", valor);
    }

    private static String escapar(String texto) {
        StringBuilder salida = new StringBuilder(texto.length() + 8);
        for (int i = 0; i < texto.length(); i++) {
            char caracter = texto.charAt(i);
            if (caracter == '\\' || caracter == '(' || caracter == ')') {
                salida.append('\\');
            }
            salida.append(caracter);
        }
        return salida.toString();
    }

    private static List<String> envolver(String texto, double anchoUtil, boolean negrita) {
        List<String> lineas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.split(" ")) {
            if (palabra.isEmpty()) {
                continue;
            }
            String candidato = actual.length() == 0 ? palabra : actual + " " + palabra;
            if (anchoTexto(candidato, negrita) <= anchoUtil) {
                actual = new StringBuilder(candidato);
                continue;
            }
            if (actual.length() > 0) {
                lineas.add(actual.toString());
                actual = new StringBuilder();
            }
            String resto = palabra;
            while (anchoTexto(resto, negrita) > anchoUtil) {
                int corte = mayorPrefijo(resto, anchoUtil, negrita);
                lineas.add(resto.substring(0, corte));
                resto = resto.substring(corte);
            }
            actual = new StringBuilder(resto);
        }
        if (actual.length() > 0 || lineas.isEmpty()) {
            lineas.add(actual.toString());
        }
        if (lineas.size() > MAX_LINEAS) {
            lineas = new ArrayList<>(lineas.subList(0, MAX_LINEAS));
            lineas.set(MAX_LINEAS - 1, conPuntos(lineas.get(MAX_LINEAS - 1), anchoUtil, negrita));
        }
        return lineas;
    }

    private static int mayorPrefijo(String texto, double anchoUtil, boolean negrita) {
        double acumulado = 0;
        for (int i = 0; i < texto.length(); i++) {
            acumulado += anchoCaracter(texto.charAt(i), negrita) * TAMANO_TEXTO / 1000.0;
            if (acumulado > anchoUtil) {
                return Math.max(1, i);
            }
        }
        return texto.length();
    }

    private static String conPuntos(String linea, double anchoUtil, boolean negrita) {
        String recortada = linea;
        while (!recortada.isEmpty() && anchoTexto(recortada + "…", negrita) > anchoUtil) {
            recortada = recortada.substring(0, recortada.length() - 1);
        }
        return recortada + "…";
    }

    private static double anchoTexto(String texto, boolean negrita) {
        return anchoTexto(texto, TAMANO_TEXTO, negrita);
    }

    private static double anchoTexto(String texto, double tamano, boolean negrita) {
        double total = 0;
        for (int i = 0; i < texto.length(); i++) {
            total += anchoCaracter(texto.charAt(i), negrita);
        }
        return total * tamano / 1000.0 * 1.01;
    }

    private static int anchoCaracter(char caracter, boolean negrita) {
        if (caracter >= 32 && caracter <= 126) {
            return (negrita ? HELVETICA_NEGRITA : HELVETICA)[caracter - 32];
        }
        switch (caracter) {
            case '·':
                return 278;
            case '—':
            case '…':
                return 1000;
            case '–':
                return 556;
            case '°':
                return 400;
            case '¿':
                return 611;
            case '¡':
                return 333;
            case 'ª':
                return 370;
            case 'º':
                return 365;
            case '€':
                return 556;
            case '×':
                return 584;
            case '“':
                return negrita ? 500 : 333;
            case '”':
                return negrita ? 500 : 333;
            case '‘':
            case '’':
                return negrita ? 278 : 222;
            default:
                break;
        }
        String base = Normalizer.normalize(String.valueOf(caracter), Normalizer.Form.NFD);
        char inicial = base.charAt(0);
        if (inicial != caracter && inicial >= 32 && inicial <= 126) {
            return anchoCaracter(inicial, negrita);
        }
        return 556;
    }

    private static byte[] ensamblar(List<byte[]> contenidos, String titulo) throws IOException {
        int paginas = contenidos.size();
        int totalObjetos = 5 + 2 * paginas;
        List<Integer> posiciones = new ArrayList<>();
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        salida.write(new byte[] {'%', 'P', 'D', 'F', '-', '1', '.', '4', '\n', '%',
            (byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, '\n'});

        StringBuilder hijos = new StringBuilder();
        for (int i = 0; i < paginas; i++) {
            hijos.append(7 + 2 * i).append(" 0 R ");
        }
        escribirObjeto(salida, posiciones, 1, "<< /Type /Catalog /Pages 2 0 R >>".getBytes(WIN_ANSI));
        escribirObjeto(salida, posiciones, 2, ("<< /Type /Pages /Kids [" + hijos + "] /Count " + paginas
            + " /MediaBox [0 0 " + numero(ANCHO_PAGINA) + " " + numero(ALTO_PAGINA) + "]"
            + " /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> >>").getBytes(WIN_ANSI));
        escribirObjeto(salida, posiciones, 3, ("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica"
            + " /Encoding /WinAnsiEncoding >>").getBytes(WIN_ANSI));
        escribirObjeto(salida, posiciones, 4, ("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold"
            + " /Encoding /WinAnsiEncoding >>").getBytes(WIN_ANSI));
        escribirObjeto(salida, posiciones, 5, ("<< /Title (" + escapar(limpiar(titulo))
            + ") /Producer (Sistema Biblioteca UTP) /CreationDate (D:"
            + LocalDateTime.now().format(FECHA_PDF) + ") >>").getBytes(WIN_ANSI));

        for (int i = 0; i < paginas; i++) {
            byte[] comprimido = comprimir(contenidos.get(i));
            ByteArrayOutputStream flujo = new ByteArrayOutputStream();
            flujo.write(("<< /Length " + comprimido.length + " /Filter /FlateDecode >>\nstream\n")
                .getBytes(WIN_ANSI));
            flujo.write(comprimido);
            flujo.write("\nendstream".getBytes(WIN_ANSI));
            escribirObjeto(salida, posiciones, 6 + 2 * i, flujo.toByteArray());
            escribirObjeto(salida, posiciones, 7 + 2 * i, ("<< /Type /Page /Parent 2 0 R /Contents "
                + (6 + 2 * i) + " 0 R >>").getBytes(WIN_ANSI));
        }

        int inicioXref = salida.size();
        StringBuilder xref = new StringBuilder("xref\n0 " + (totalObjetos + 1) + "\n");
        xref.append("0000000000 65535 f \n");
        for (int posicion : posiciones) {
            xref.append(String.format(Locale.US, "%010d 00000 n \n", posicion));
        }
        xref.append("trailer\n<< /Size ").append(totalObjetos + 1)
            .append(" /Root 1 0 R /Info 5 0 R >>\nstartxref\n").append(inicioXref).append("\n%%EOF\n");
        salida.write(xref.toString().getBytes(WIN_ANSI));
        return salida.toByteArray();
    }

    private static void escribirObjeto(ByteArrayOutputStream salida, List<Integer> posiciones,
                                       int id, byte[] cuerpo) throws IOException {
        posiciones.add(salida.size());
        salida.write((id + " 0 obj\n").getBytes(WIN_ANSI));
        salida.write(cuerpo);
        salida.write("\nendobj\n".getBytes(WIN_ANSI));
    }

    private static byte[] comprimir(byte[] datos) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Deflater compresor = new Deflater(Deflater.BEST_COMPRESSION);
        try (DeflaterOutputStream flujo = new DeflaterOutputStream(salida, compresor)) {
            flujo.write(datos);
        } finally {
            compresor.end();
        }
        return salida.toByteArray();
    }
}
