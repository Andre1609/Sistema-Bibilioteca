package reportes;

public enum FormatoExportacion {
    CSV("csv", "Archivo CSV (*.csv)"),
    PDF("pdf", "Documento PDF (*.pdf)");

    private final String extension;
    private final String descripcion;

    FormatoExportacion(String extension, String descripcion) {
        this.extension = extension;
        this.descripcion = descripcion;
    }

    public String getExtension() {
        return extension;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
