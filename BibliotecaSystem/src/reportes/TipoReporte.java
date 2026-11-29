package reportes;

public enum TipoReporte {
    LIBROS_MAS_PRESTADOS("Libros más prestados", "libros-mas-prestados", false),
    PRESTAMOS_ACTIVOS("Préstamos activos", "prestamos-activos", false),
    PRESTAMOS_VENCIDOS("Préstamos vencidos", "prestamos-vencidos", false),
    MULTAS_PENDIENTES("Multas pendientes", "multas-pendientes", false),
    HISTORIAL_GENERAL("Historial general", "historial-general", false),
    AUDITORIA("Auditoría del sistema", "auditoria", true);

    private final String titulo;
    private final String archivo;
    private final boolean soloAdministrador;

    TipoReporte(String titulo, String archivo, boolean soloAdministrador) {
        this.titulo = titulo;
        this.archivo = archivo;
        this.soloAdministrador = soloAdministrador;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getArchivo() {
        return archivo;
    }

    public boolean requiereAdministrador() {
        return soloAdministrador;
    }
}
