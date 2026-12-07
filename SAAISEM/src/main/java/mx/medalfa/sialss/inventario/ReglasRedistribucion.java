/*
 * Document   : ReglasRedistribucion
 * Created on : 07/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import mx.medalfa.sialss.config.PermisosUsuario;

/**
 * Reglas de la Redistribución HH (mover piezas de un lote a otra ubicación), sin base de datos. Son las mismas que
 * tenían leerInsRedistClave.jsp (botón "Seleccionar") e ingCantRedist.jsp / redistribuirdatos_2.js (ubicación nueva),
 * más las que se agregaron para mover varios lotes a la vez y por Excel:
 * <ul>
 * <li>la ubicación nueva no puede ser la misma de la que sale (por clave o por código de barras);</li>
 * <li>el lote no cambia de proyecto: no puede ir a una ubicación propia de otro proyecto (ABR, ABR-APE, ABR-RF y sus
 * "nueva_" de la nomenclatura de tb_proyectos).</li>
 * </ul>
 * Quién puede mover ACOPIO o conciliación sale de la base (PermisosUsuario: REDIST_ACOPIO, REDIST_CONCILIACION), no del
 * código: aquí llegan los permisos del usuario ya leídos.
 */
public final class ReglasRedistribucion {

    /** Ubicaciones que, de origen o de destino, avisan por correo (CorreoConfirmaAT), como RedistribucionDaoImpl. */
    private static final Set<String> AVISO_CORREO = Set.of("AT", "A0T", "ACOPIO", "ONCO", "REDFRIA", "CONTROLADO",
            "APE", "MERMA", "CADUCADOS");

    private static final String[] SUFIJOS_PROYECTO = {"", "-APE", "-RF"};

    private ReglasRedistribucion() {
    }

    /**
     * ¿Se puede sacar el lote de su ubicación? null si sí; si no, el motivo.
     *
     * @param desUbi   F_DesUbi de la ubicación actual
     * @param origen   F_Origen del lote
     * @param permisos permisos del usuario ({@link PermisosUsuario#de})
     */
    public static String motivoOrigen(String desUbi, String origen, Set<String> permisos) {
        String d = desUbi == null ? "" : desUbi;
        if (d.contains("MERMA-REDFRIA")) {
            return "lo que está en " + d + " no se puede mover";
        }
        if (d.contains("ACOPIO") || "14".equals(origen)) {
            return permisos.contains(PermisosUsuario.REDIST_ACOPIO) ? null
                    : "solo los usuarios autorizados mueven lo que está en ACOPIO o con origen 14";
        }
        if (d.contains("ST-AT")) {
            return null;
        }
        if (d.equals("CONCILIACION-INV") || d.contains("AT") || d.contains("AECONCILIACIONINV")
                || d.contains("STCONCILIACIONINV")) {
            return permisos.contains(PermisosUsuario.REDIST_CONCILIACION) ? null
                    : "solo los usuarios autorizados mueven lo que está en " + d;
        }
        return null;
    }

    /**
     * ¿Puede el lote ir a esta ubicación? null si sí; si no, el motivo. No revisa que la ubicación exista ni el
     * proyecto (eso lo hace quien tiene la base): solo el nombre.
     *
     * @param destino    F_ClaUbi de la ubicación nueva
     * @param origen     F_ClaUbi de la ubicación actual
     * @param cbOrigen   F_Cb de la ubicación actual (el lector puede mandar el código de barras)
     * @param controlado la clave está en tb_controlados
     * @param permisos   permisos del usuario ({@link PermisosUsuario#de})
     */
    public static String motivoDestino(String destino, String origen, String cbOrigen, boolean controlado,
                                       Set<String> permisos) {
        String d = destino == null ? "" : destino.trim().toUpperCase(Locale.ROOT);
        if (d.isEmpty()) {
            return "falta la ubicación nueva";
        }
        if (d.equalsIgnoreCase(origen == null ? "" : origen.trim())
                || (cbOrigen != null && d.equals(cbOrigen.trim()))) {
            return "la ubicación nueva no puede ser la misma de la que sale (" + origen + ")";
        }
        if (d.contains("COVID")) {
            return "no se puede mover a " + destino;
        }
        if (!permisos.contains(PermisosUsuario.REDIST_CONCILIACION) && !d.contains("STAT")
                && (d.equals("CONCILIACIONINV") || d.contains("AT") || d.contains("AECONCILIACIONINV")
                || d.contains("STCONCILIACIONINV") || d.contains("MERMAREDFRIA"))) {
            return "solo los usuarios autorizados mueven a " + destino;
        }
        if (controlado && !(d.contains("CONTROLADO") || d.contains("CTR") || d.equals("CONCILIACIONINV"))) {
            return "la clave es de controlado y " + destino + " no es una ubicación de controlado";
        }
        return null;
    }

    /** "MDF-26-" → "MDF" (la abreviatura del proyecto en sus ubicaciones). */
    public static String abreviatura(String nomenclatura) {
        if (nomenclatura == null) {
            return "";
        }
        String n = nomenclatura.trim();
        int guion = n.indexOf('-');
        return (guion < 0 ? n : n.substring(0, guion)).toUpperCase(Locale.ROOT);
    }

    /**
     * Proyecto dueño de una ubicación (ABR, ABR-APE, ABR-RF, nueva_ABR, nueva_ABR-APE, nueva_ABR-RF), o null si la
     * ubicación es general.
     *
     * @param abreviaturas abreviatura → F_Id del proyecto
     */
    public static Integer proyectoDeUbicacion(String claUbi, Map<String, Integer> abreviaturas) {
        if (claUbi == null) {
            return null;
        }
        String u = claUbi.trim().toUpperCase(Locale.ROOT);
        if (u.startsWith("NUEVA_")) {
            u = u.substring("NUEVA_".length());
        }
        for (Map.Entry<String, Integer> e : abreviaturas.entrySet()) {
            if (e.getKey().isEmpty()) {
                continue;
            }
            for (String s : SUFIJOS_PROYECTO) {
                if (u.equals(e.getKey() + s)) {
                    return e.getValue();
                }
            }
        }
        return null;
    }

    /** ¿La ubicación nueva es de otro proyecto? null si no; si sí, el motivo. */
    public static String motivoProyecto(String destino, int proyectoLote, String nombreProyectoLote,
                                        Map<String, Integer> abreviaturas) {
        Integer dueno = proyectoDeUbicacion(destino, abreviaturas);
        if (dueno != null && dueno != proyectoLote) {
            return destino + " es una ubicación de otro proyecto: el lote es de " + nombreProyectoLote
                    + " y no puede cambiar de proyecto";
        }
        return null;
    }

    /** Palabras de las ubicaciones que piden contraseña y motivo (en la clave o la descripción, sin acentos). */
    private static final String[] CON_MOTIVO = {"MERMA", "DESTRUC", "CUARENTENA", "RESGUARDO"};

    /** El motivo va a tb_movinv.F_Comentarios, varchar(100). */
    public static final int MOTIVO_MAXIMO = 100;
    public static final int MOTIVO_MINIMO = 5;

    /**
     * ¿La ubicación nueva es de merma, destrucción, cuarentena o resguardo? Entonces se pide la contraseña del usuario
     * y un motivo, que queda en la observación del kardex.
     */
    public static boolean pideMotivo(String claUbi, String desUbi) {
        String t = java.text.Normalizer.normalize((claUbi == null ? "" : claUbi) + " " + (desUbi == null ? "" : desUbi),
                java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
        for (String p : CON_MOTIVO) {
            if (t.contains(p)) {
                return true;
            }
        }
        return false;
    }

    /** ¿El motivo escrito sirve? null si sí; si no, por qué. */
    public static String motivoInvalido(String motivo, String destino) {
        String m = motivo == null ? "" : motivo.trim();
        if (m.isEmpty()) {
            return destino + " es de merma, destrucción, cuarentena o resguardo: escriba el motivo";
        }
        if (m.length() < MOTIVO_MINIMO) {
            return "el motivo debe tener al menos " + MOTIVO_MINIMO + " letras";
        }
        if (m.length() > MOTIVO_MAXIMO) {
            return "el motivo tiene " + m.length() + " letras; el máximo es " + MOTIVO_MAXIMO;
        }
        return null;
    }

    /** ¿Se avisa por correo este movimiento? (mismas ubicaciones que RedistribucionDaoImpl). */
    public static boolean avisaPorCorreo(String destino, String origen) {
        return AVISO_CORREO.contains(destino) || AVISO_CORREO.contains(origen);
    }
}
