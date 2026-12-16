/*
 * Document   : EstatusLote
 * Created on : 01/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package mx.medalfa.sialss.inventario;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Estado del lote (tb_estatus_lote, script despliegue/estatus_lote.sql). Medicamentos entran como {@link #VIGENTE} y
 * equipos como {@link #DISPONIBLE}, salvo que el usuario elija otro estado de su lista.
 */
public final class EstatusLote {

    public static final int VIGENTE = 1;
    public static final int CADUCADO = 2;
    public static final int CUARENTENA = 4;
    public static final int DISPONIBLE = 19;
    public static final int RETIRO = 22;
    public static final String MEDICAMENTO = "MEDICAMENTO";
    public static final String EQUIPO = "EQUIPO";

    private static final Logger LOG = Logger.getLogger(EstatusLote.class.getName());

    private EstatusLote() {
    }

    /** Estado por defecto de cada tipo. */
    public static int porDefecto(String aplica) {
        return EQUIPO.equals(aplica) ? DISPONIBLE : VIGENTE;
    }

    /** Estados activos de un tipo (los suyos y los de AMBOS), el de por defecto primero y luego por id: {id, nombre}. */
    public static List<Map<String, String>> lista(Connection c, String aplica) throws SQLException {
        List<Map<String, String>> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT F_IdEstatus, F_Estatus FROM tb_estatus_lote "
                + "WHERE F_Activo = 1 AND F_Aplica IN (?, 'AMBOS') ORDER BY F_IdEstatus = ? DESC, F_IdEstatus", aplica, porDefecto(aplica))) {
            Map<String, String> p = new LinkedHashMap<>();
            p.put("id", f.get(1));
            p.put("nombre", f.get(2));
            l.add(p);
        }
        return l;
    }

    /** Ids de los estados que se pueden remisionar (despliegue/estatus_lote_surtible.sql). */
    public static List<Integer> surtibles(Connection c) throws SQLException {
        List<Integer> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT F_IdEstatus FROM tb_estatus_lote WHERE F_Surtible = 1")) {
            l.add(Integer.valueOf(f.get(1)));
        }
        return l;
    }

    /** Todos los estados (para mostrar el nombre de cualquier lote): {id, nombre, aplica}. */
    public static List<Map<String, String>> todos(Connection c) throws SQLException {
        List<Map<String, String>> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT F_IdEstatus, F_Estatus, F_Aplica FROM tb_estatus_lote ORDER BY F_IdEstatus")) {
            Map<String, String> p = new LinkedHashMap<>();
            p.put("id", f.get(1));
            p.put("nombre", f.get(2));
            p.put("aplica", f.get(3));
            l.add(p);
        }
        return l;
    }

    /**
     * Lee el estado elegido: vacío = el de por defecto del tipo; si no es un número o no es un estado activo de ese
     * tipo, devuelve null (el que llama rechaza la captura).
     */
    public static Integer elegido(Connection c, String valor, String aplica) throws SQLException {
        if (valor == null || valor.isBlank()) {
            return porDefecto(aplica);
        }
        int id;
        try {
            id = Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            return null;
        }
        return Consultas.lista(c, "SELECT 1 FROM tb_estatus_lote WHERE F_IdEstatus = ? AND F_Activo = 1 "
                + "AND F_Aplica IN (?, 'AMBOS')", id, aplica).isEmpty() ? null : id;
    }

    /**
     * Para los servlets anteriores (sin conexión propia): el estado elegido, o el de por defecto del tipo si viene
     * vacío, no es válido o la base no tiene el catálogo. Siempre devuelve un número (seguro para armar SQL).
     */
    public static int elegidoODefecto(String valor, String aplica) {
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            Integer id = elegido(c, valor, aplica);
            if (id == null) {
                LOG.log(Level.WARNING, "Estado de lote no válido: {0}; se usa el de por defecto", valor);
                return porDefecto(aplica);
            }
            return id;
        } catch (SQLException ex) {
            LOG.log(Level.WARNING, "Catálogo de estado de lote", ex);
            return porDefecto(aplica);
        }
    }

    /**
     * Opciones HTML (&lt;option&gt;) para las pantallas JSP anteriores; marca {@code seleccionado} (o el de por
     * defecto). Si la base no tiene el catálogo, deja solo la opción por defecto para no romper la captura.
     */
    public static String opciones(String aplica, Integer seleccionado) {
        int sel = seleccionado != null ? seleccionado : porDefecto(aplica);
        StringBuilder sb = new StringBuilder();
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            for (Map<String, String> e : lista(c, aplica)) {
                String id = e.get("id");
                sb.append("<option value=\"").append(id).append('"')
                        .append(String.valueOf(sel).equals(id) ? " selected" : "").append('>')
                        .append(mx.medalfa.sialss.seguridad.Html.escapar(e.get("nombre"))).append("</option>");
            }
        } catch (SQLException ex) {
            LOG.log(Level.WARNING, "Catálogo de estado de lote", ex);
        }
        if (sb.length() == 0) {
            sb.append("<option value=\"\" selected>").append(EQUIPO.equals(aplica) ? "DISPONIBLE" : "VIGENTE").append("</option>");
        }
        return sb.toString();
    }
}
