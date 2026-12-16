/*
 * Document   : ReglaRemision
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package mx.medalfa.sialss.facturacion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import mx.medalfa.sialss.inventario.EstatusLote;

/**
 * Tipo de remisión del "Parámetro Facturación" del usuario (tb_parametrousuario.F_TipoRemision) y la regla que deben
 * cumplir los lotes que se remisionan, en la facturación automática y en la manual.
 * <table>
 * <tr><th>Tipo</th><th>Caducidad del lote (F_FecCad)</th><th>Ubicación</th></tr>
 * <tr><td>NORMAL (por defecto)</td><td>más de 3 meses a partir de hoy</td><td>la del parámetro, sin las de destrucción</td></tr>
 * <tr><td>CADUCADOS</td><td>hasta 7 días a partir de hoy (incluye los ya caducados)</td><td>la del parámetro, sin las de destrucción</td></tr>
 * <tr><td>PROXIMOS</td><td>entre 1 día y 3 meses a partir de hoy</td><td>la del parámetro, sin las de destrucción</td></tr>
 * <tr><td>DESTRUCCION</td><td>sin rango de fecha</td><td>solo ubicaciones de destrucción</td></tr>
 * </table>
 * Una ubicación es de destrucción si su estatus (tb_ubica.Estatus → tb_ubicasts.Desc_Sts) es DESTRUCCION
 * (despliegue/tipo_remision.sql lo agrega al catálogo).
 * Además, el estado del lote (tb_lote.F_IdEstatus) debe permitir la salida: {@link #estado}.
 * <p>
 * Las consultas de lotes reciben la regla de dos formas: {@link #ubicacion} cambia el filtro de ubicación del
 * parámetro (tb_ubicafact.F_UbicaSQL / F_UbicaSQL2, el "WHERE F_Ubica IN (...)" que ya llevan todas) y
 * {@link #sinCaducidadFija} quita de la consulta las condiciones de caducidad escritas a mano (F_FecCad &gt;= CURDATE(),
 * &lt; CURDATE(), los días de controlados, la regla de unidades rurales), porque ahora la caducidad la decide el tipo.
 */
public final class ReglaRemision {

    public enum Tipo {
        NORMAL("Normal", "Caducidad mayor a 3 meses"),
        CADUCADOS("Caducados", "Caducidad hasta 7 días a partir de hoy, incluye caducados"),
        PROXIMOS("Próximos a caducar", "Caducidad entre 1 día y 3 meses"),
        DESTRUCCION("Para destrucción", "Sin rango de fecha; solo lotes en ubicación de destrucción");

        public final String nombre;
        public final String regla;

        Tipo(String nombre, String regla) {
            this.nombre = nombre;
            this.regla = regla;
        }

        /** El tipo guardado, o NORMAL si viene vacío o no existe. */
        public static Tipo de(String valor) {
            if (valor != null) {
                for (Tipo t : values()) {
                    if (t.name().equalsIgnoreCase(valor.trim())) {
                        return t;
                    }
                }
            }
            return NORMAL;
        }
    }

    /** Ubicaciones de destrucción (subconsulta para IN / NOT IN). */
    public static final String UBICACIONES_DESTRUCCION = "(SELECT ud.F_ClaUbi FROM tb_ubica ud INNER JOIN tb_ubicasts sd"
            + " ON sd.Id_Sts_ubica = ud.Estatus WHERE sd.Desc_Sts LIKE 'DESTRUC%')";

    private static final Pattern PREFIJO = Pattern.compile("(?i)WHERE\\s+(\\w+\\.)?F_Ubica\\b");
    /** "AND [alias.]F_FecCad op CURDATE()[+n]" o "op DATE_ADD(CURDATE(), INTERVAL n DAY)". */
    private static final Pattern CADUCIDAD_FIJA = Pattern.compile("(?i)\\s+AND\\s+(\\w+\\.)?F_FecCad\\s*(<=|>=|<|>)\\s*"
            + "(CURDATE\\(\\)(\\s*\\+\\s*\\d+)?|DATE_ADD\\(\\s*CURDATE\\(\\)\\s*,\\s*INTERVAL\\s+[^)]*\\))");
    /** Regla anterior de unidades rurales (más de un mes). */
    private static final Pattern CADUCIDAD_RURAL = Pattern.compile("(?i)\\s+AND\\s+TIMESTAMPDIFF\\(\\s*MONTH\\s*,\\s*DATE_SUB\\("
            + "\\s*CURDATE\\(\\)\\s*,\\s*INTERVAL\\s+DAYOFMONTH\\(\\s*CURDATE\\(\\)\\s*\\)\\s*-\\s*1\\s+DAY\\s*\\)\\s*,\\s*(\\w+\\.)?F_FecCad\\s*\\)\\s*>\\s*1");

    private ReglaRemision() {
    }

    /** Tipo de remisión del usuario; NORMAL si no tiene parámetro o si aún no se aplicó despliegue/tipo_remision.sql. */
    public static Tipo deUsuario(Connection c, String usuario) {
        try (PreparedStatement ps = c.prepareStatement("SELECT F_TipoRemision FROM tb_parametrousuario WHERE F_Usuario = ? LIMIT 1")) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Tipo.de(rs.getString(1)) : Tipo.NORMAL;
            }
        } catch (SQLException e) {
            Logger.getLogger(ReglaRemision.class.getName()).log(Level.WARNING,
                    "Sin tb_parametrousuario.F_TipoRemision (¿falta despliegue/tipo_remision.sql?); se usa NORMAL.", e);
            return Tipo.NORMAL;
        }
    }

    /**
     * Condición de caducidad del tipo, con el alias de tb_lote ("" o "l."). Va entre paréntesis para que
     * {@link #sinCaducidadFija} no la confunda con una caducidad escrita a mano y la quite.
     */
    public static String caducidad(Tipo t, String alias) {
        String a = alias == null ? "" : alias;
        switch (t) {
            case CADUCADOS:
                return "(" + a + "F_FecCad <= DATE_ADD(CURDATE(), INTERVAL 7 DAY))";
            case PROXIMOS:
                return "(" + a + "F_FecCad BETWEEN DATE_ADD(CURDATE(), INTERVAL 1 DAY) AND DATE_ADD(CURDATE(), INTERVAL 3 MONTH))";
            case DESTRUCCION:
                return "(1 = 1)";
            default:
                return "(" + a + "F_FecCad > DATE_ADD(CURDATE(), INTERVAL 3 MONTH))";
        }
    }

    /**
     * Condición del estado del lote (despliegue/estatus_lote_surtible.sql). NORMAL y PROXIMOS: solo estados surtibles;
     * CADUCADOS: también CADUCADO; DESTRUCCION: cualquiera menos CUARENTENA y RETIRO.
     */
    public static String estado(Tipo t, String alias) {
        String a = alias == null ? "" : alias;
        if (t == Tipo.DESTRUCCION) {
            return a + "F_IdEstatus NOT IN (" + EstatusLote.CUARENTENA + ", " + EstatusLote.RETIRO + ")";
        }
        return a + "F_IdEstatus IN (SELECT es.F_IdEstatus FROM tb_estatus_lote es WHERE es.F_Surtible = 1"
                + (t == Tipo.CADUCADOS ? " OR es.F_IdEstatus = " + EstatusLote.CADUCADO : "") + ")";
    }

    /** Solo agrega el estado al filtro de ubicación; para las remisiones anteriores, que conservan su propia caducidad. */
    public static String conEstado(String ubicaDesc, Tipo t) {
        String u = ubicaDesc == null ? "" : ubicaDesc.trim();
        Matcher m = PREFIJO.matcher(u);
        String alias = m.find() && m.group(1) != null ? m.group(1) : "";
        return " " + (u.isEmpty() ? "WHERE 1 = 1" : u) + " AND " + estado(t, alias) + " ";
    }

    /** Condición completa del lote (caducidad, estado y ubicación de destrucción), sin la ubicación del parámetro. */
    public static String condicionLote(Tipo t, String alias) {
        String a = alias == null ? "" : alias;
        if (t == Tipo.DESTRUCCION) {
            return a + "F_Ubica IN " + UBICACIONES_DESTRUCCION + " AND " + estado(t, a);
        }
        return a + "F_Ubica NOT IN " + UBICACIONES_DESTRUCCION + " AND " + caducidad(t, a) + " AND " + estado(t, a);
    }

    /**
     * Filtro de ubicación del parámetro (p. ej. "WHERE F_Ubica IN ('PPC')") con la regla del tipo. En DESTRUCCION las
     * ubicaciones del parámetro se cambian por las de destrucción; en los demás se les agrega la caducidad y se quitan
     * las de destrucción.
     */
    public static String ubicacion(String ubicaDesc, Tipo t) {
        String u = ubicaDesc == null ? "" : ubicaDesc.trim();
        String alias = "";
        Matcher m = PREFIJO.matcher(u);
        if (m.find() && m.group(1) != null) {
            alias = m.group(1);
        }
        if (t == Tipo.DESTRUCCION) {
            return " WHERE " + condicionLote(t, alias) + " ";
        }
        if (u.isEmpty()) {
            u = "WHERE 1 = 1";
        }
        return " " + u + " AND " + condicionLote(t, alias) + " ";
    }

    /** Quita las condiciones de caducidad escritas a mano en una consulta de lotes; la caducidad la pone el tipo. */
    public static String sinCaducidadFija(String sql) {
        if (sql == null) {
            return null;
        }
        return CADUCIDAD_RURAL.matcher(CADUCIDAD_FIJA.matcher(sql).replaceAll("")).replaceAll("");
    }
}
