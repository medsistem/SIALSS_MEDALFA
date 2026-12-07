/*
 * Document   : SubidaSegura
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import java.util.Locale;
import java.util.Set;

/**
 * Saneo del nombre de los archivos que suben los usuarios, para que no se pueda guardar un archivo ejecutable
 * (por ejemplo un .jsp) dentro de la aplicación ni salir de la carpeta de subidas con "..".
 * <p>
 * Las cargas antiguas guardaban el archivo con el nombre que mandaba el navegador, dentro del directorio público;
 * así se podía subir y ejecutar código en el servidor. {@link #nombreSeguro(String)} deja solo el nombre del archivo
 * (sin ruta), exige una extensión de la lista blanca y rechaza cualquier otra cosa.
 */
public final class SubidaSegura {

    /** Extensiones que las cargas del sistema esperan (Excel, CSV, PDF, texto). Nunca ejecutables. */
    public static final Set<String> EXTENSIONES = Set.of("xls", "xlsx", "xlsm", "csv", "pdf", "txt");

    private SubidaSegura() {
    }

    /**
     * El nombre del archivo sin ruta y validado. Lanza {@link IllegalArgumentException} si viene vacío, trae separadores
     * de ruta o su extensión no está permitida (el servlet lo toma como carga rechazada).
     */
    public static String nombreSeguro(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("Archivo sin nombre.");
        }
        // Solo el nombre del archivo: corta rutas tipo "../x", "C:\...", "carpeta/x".
        String base = nombre.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).trim();
        if (base.isEmpty() || base.equals(".") || base.equals("..") || base.contains("\u0000")) {
            throw new IllegalArgumentException("Nombre de archivo no válido.");
        }
        int punto = base.lastIndexOf('.');
        String ext = punto < 0 ? "" : base.substring(punto + 1).toLowerCase(Locale.ROOT);
        if (!EXTENSIONES.contains(ext)) {
            throw new IllegalArgumentException("Solo se aceptan archivos " + String.join(", ", EXTENSIONES) + ".");
        }
        return base;
    }
}
