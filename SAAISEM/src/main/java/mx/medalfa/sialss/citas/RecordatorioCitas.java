/*
 * Document   : RecordatorioCitas
 * Created on : 04/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.citas;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.Entorno;

/**
 * Recordatorio de las citas de entrega del día al iniciar sesión (jspf/recordatorioCitas.jspf en main_menu.jsp).
 * Lo ven los usuarios de Almacén cuya área (tb_usuarios.F_Area) está en CITAS_RECORDATORIO_AREAS del .env
 * (por omisión 10 = RECIBO). El login marca la sesión y el menú lo muestra una sola vez.
 */
public final class RecordatorioCitas {

    /** Atributo de sesión que pone el login cuando hay que mostrar el recordatorio. */
    public static final String ATRIBUTO = "sialssRecordatorioCitas";
    static final String AREAS_POR_DEFECTO = "10";

    private RecordatorioCitas() {
    }

    /** Áreas que reciben el recordatorio, separadas por coma en el .env. */
    static Set<String> areas(String valor) {
        String v = valor == null || valor.isBlank() ? AREAS_POR_DEFECTO : valor;
        return Arrays.stream(v.split(",")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
    }

    /** true si el área del usuario recibe el recordatorio. */
    public static boolean aplica(String area) {
        return area != null && areas(Entorno.get("CITAS_RECORDATORIO_AREAS", AREAS_POR_DEFECTO)).contains(area.trim());
    }

    /** Citas agendadas (no canceladas) de hoy, por hora de inicio. */
    public static List<Map<String, Object>> deHoy() throws SQLException {
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            return new CitasDao(c).citas("WHERE ce.F_Fecha = ? AND ce.F_Status = 'A' ORDER BY ce.F_HoraIni, ce.F_NoCompra",
                    LocalDate.now());
        }
    }

    /** Situación de una cita respecto a la hora actual: "Pasó", "En curso" o "Próxima". */
    public static String situacion(String inicio, String fin, LocalTime ahora) {
        LocalTime i = LocalTime.parse(inicio);
        LocalTime f = LocalTime.parse(fin);
        if (!ahora.isBefore(f)) {
            return "Pasó";
        }
        return ahora.isBefore(i) ? "Próxima" : "En curso";
    }
}
