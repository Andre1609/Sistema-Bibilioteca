package controlador;

import reportes.ExportadorCSV;
import reportes.ExportadorPDF;
import reportes.FormatoExportacion;
import reportes.ReporteDAO;
import reportes.TablaReporte;
import reportes.TipoReporte;
import servicios.AuditoriaService;
import util.SesionActual;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReporteController {
    private static final Logger LOGGER = Logger.getLogger(ReporteController.class.getName());

    private final ReporteDAO reporteDAO = new ReporteDAO();

    public boolean puedeVer(TipoReporte tipo) {
        return !tipo.requiereAdministrador() || SesionActual.esAdministrador();
    }

    public Resultado<TablaReporte> generar(TipoReporte tipo) {
        if (!puedeVer(tipo)) {
            return Resultado.error("Solo un administrador puede consultar este reporte.");
        }
        try {
            return Resultado.exito("Reporte generado.", reporteDAO.generar(tipo));
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "No se pudo generar el reporte " + tipo, e);
            return Resultado.error("No se pudo generar el reporte.\nVerifique la conexión con la base de datos.");
        }
    }

    public Resultado<Path> exportar(TablaReporte tabla, Path destino, FormatoExportacion formato) {
        try {
            switch (formato) {
                case CSV -> ExportadorCSV.exportar(tabla, destino);
                case PDF -> ExportadorPDF.exportar(tabla, destino, nombreUsuarioActual());
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo exportar el reporte " + tabla.titulo(), e);
            return Resultado.error("No se pudo guardar el archivo.\nVerifique la ruta y los permisos.");
        }
        AuditoriaService.registrar("EXPORTÓ REPORTE", tabla.titulo() + " (" + formato.name() + ")");
        return Resultado.exito("Reporte exportado correctamente.", destino);
    }

    private String nombreUsuarioActual() {
        return SesionActual.getUsuario() == null ? null : SesionActual.getUsuario().getNombreMostrar();
    }
}
