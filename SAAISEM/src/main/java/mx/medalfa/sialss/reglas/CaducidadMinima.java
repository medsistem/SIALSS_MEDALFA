/*
 * Document   : CaducidadMinima
 * Created on : 16/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package mx.medalfa.sialss.reglas;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Caducidad mínima al recibir, por proyecto (tb_proyecto_regla, pantalla Reglas por Proyecto). Es la única regla de la
 * entrada manual, la automática, sus ediciones y el ingreso a existencias:
 * <ul>
 * <li>con los meses mínimos o más, contados desde el día en que se capturó, se recibe;</li>
 * <li>con menos, pero con los meses mínimos con carta, solo si la remisión tiene la carta canje de esa clave y lote;</li>
 * <li>con menos que eso, se rechaza.</li>
 * </ul>
 * Un proyecto sin regla se comporta como antes.
 */
public final class CaducidadMinima {

    private static final Logger LOG = Logger.getLogger(CaducidadMinima.class.getName());
    private static final DateTimeFormatter DMA = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    /** Con uno o dos dígitos en día y mes, como los acepta la base. */
    private static final DateTimeFormatter LEE_DMA = DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter LEE_AMD = DateTimeFormatter.ofPattern("uuuu-M-d").withResolverStyle(ResolverStyle.STRICT);
    private static final int TABLA_NO_EXISTE = 1146;
    private static final String RENGLON = "SELECT F_Proyectos, F_FecApl, F_OrdCom, F_FolRemi, F_Provee, F_ClaPro, F_Lote, F_FecCad "
            + "FROM tb_compratemp WHERE ";

    /** mesesCanje es null si el proyecto no acepta menos caducidad ni con carta canje. */
    public record Regla(int meses, Integer mesesCanje) {
    }

    private interface Revision {
        String en(Connection c) throws SQLException;
    }

    private CaducidadMinima() {
    }

    /** aaaa-mm-dd o dd/mm/aaaa; null si no es una fecha que exista. */
    static LocalDate fecha(String t) {
        if (t == null) {
            return null;
        }
        String s = t.trim();
        try {
            return s.contains("/") ? LocalDate.parse(s, LEE_DMA) : LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s, LEE_AMD);
        } catch (DateTimeException e) {
            return null;
        }
    }

    /** Motivo del rechazo, o null si el lote se puede recibir. */
    static String motivo(Regla regla, LocalDate recibo, LocalDate caducidad, boolean conCarta, String clave, String lote) {
        if (regla == null) {
            return null;
        }
        String cual = "El lote " + lote + " de la clave " + clave;
        if (caducidad == null) {
            return cual + " no tiene una caducidad válida.";
        }
        if (!caducidad.isBefore(recibo.plusMonths(regla.meses()))) {
            return null;
        }
        String base = cual + " caduca el " + caducidad.format(DMA) + " y el proyecto pide al menos " + regla.meses() + " meses";
        if (regla.mesesCanje() == null) {
            return base + ".";
        }
        if (caducidad.isBefore(recibo.plusMonths(regla.mesesCanje()))) {
            return base + ", o " + regla.mesesCanje() + " con carta canje.";
        }
        return conCarta ? null : base + ". Para recibirlo, guarde primero la carta canje de esta remisión con esa clave y ese lote.";
    }

    /** Reglas por id de proyecto, solo los que tienen mínimo. Vacío si todavía no se aplica proyecto_reglas.sql. */
    static Map<String, Regla> todas(Connection c) throws SQLException {
        Map<String, Regla> r = new TreeMap<>();
        try {
            for (Fila f : Consultas.lista(c, "SELECT F_IdProyecto, F_MesesRecibo, IFNULL(F_MesesReciboCanje, '') "
                    + "FROM tb_proyecto_regla WHERE F_MesesRecibo IS NOT NULL")) {
                r.put(f.get(1), new Regla(f.entero(2), f.get(3).isEmpty() ? null : f.entero(3)));
            }
        } catch (SQLException e) {
            if (e.getErrorCode() != TABLA_NO_EXISTE) {
                throw e;
            }
            LOG.warning("Falta aplicar proyecto_reglas.sql: no se revisa la caducidad mínima por proyecto.");
        }
        return r;
    }

    private static String limpio(String t) {
        return t == null ? "" : t.trim();
    }

    private static boolean conCarta(Connection c, String orden, String remision, String proveedor, String clave, String lote,
            LocalDate caducidad) throws SQLException {
        return !Consultas.lista(c, "SELECT F_IdCarta FROM tb_carta_proveedor WHERE F_Activa = 1 AND F_Tipo = 'CANJE' "
                + "AND F_OrdCom = ? AND F_FolRemi = ? AND F_Provee = ? AND F_ClaPro = ? AND TRIM(F_Lote) = ? "
                + "AND (F_FecCad IS NULL OR F_FecCad = ?) LIMIT 1",
                limpio(orden), limpio(remision), limpio(proveedor), limpio(clave), limpio(lote), caducidad.toString()).isEmpty();
    }

    private static String revisar(Connection c, String proyecto, LocalDate recibo, String orden, String remision,
            String proveedor, String clave, String lote, String caducidad) throws SQLException {
        Regla r = todas(c).get(limpio(proyecto));
        if (r == null) {
            return null;
        }
        LocalDate cad = fecha(caducidad);
        boolean carta = cad != null && conCarta(c, orden, remision, proveedor, clave, lote, cad);
        return motivo(r, recibo, cad, carta, limpio(clave), limpio(lote));
    }

    /** Captura nueva (entrada manual y automática). Devuelve el aviso para el usuario, o null si se puede guardar. */
    public static String deCaptura(String proyecto, String orden, String remision, String proveedor, String clave,
            String lote, String caducidad) {
        return conBase(c -> revisar(c, proyecto, LocalDate.now(), orden, remision, proveedor, clave, lote, caducidad));
    }

    /** Edición de un renglón ya capturado, con el lote y la caducidad nuevos. */
    public static String deEdicion(String idCompra, String lote, String caducidad) {
        return conBase(c -> {
            for (Fila f : Consultas.lista(c, RENGLON + "F_IdCom = ?", limpio(idCompra))) {
                return revisar(c, f.get(1), fecha(f.get(2)), f.get(3), f.get(4), f.get(5), f.get(6), lote, caducidad);
            }
            return null;
        });
    }

    /** Ingreso a existencias de la remisión completa, o de un solo renglón si se da su id. */
    public static String deIngreso(String orden, String remision, String idCompra) {
        return conBase(c -> {
            List<Fila> renglones = idCompra == null
                    ? Consultas.lista(c, RENGLON + "F_OrdCom = ? AND F_FolRemi = ?", orden, remision)
                    : Consultas.lista(c, RENGLON + "F_OrdCom = ? AND F_FolRemi = ? AND F_IdCom = ?", orden, remision, idCompra);
            List<String> avisos = new ArrayList<>();
            for (Fila f : renglones) {
                String m = revisar(c, f.get(1), fecha(f.get(2)), f.get(3), f.get(4), f.get(5), f.get(6), f.get(7), f.get(8));
                if (m != null) {
                    avisos.add(m);
                }
            }
            return avisos.isEmpty() ? null : String.join(" ", avisos);
        });
    }

    /** Si la base falla no se deja pasar el lote: se avisa. */
    private static String conBase(Revision r) {
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            String m = r.en(c);
            return m == null ? null : m + " No se guardó ningún cambio.";
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Caducidad mínima del proyecto", e);
            return ErrorBase.mensaje(e);
        }
    }

    /** Ids de los proyectos con regla ({@code [3,4]}), para que captura.jsp no les aplique su límite de 9 meses. */
    public static String proyectosConRegla() {
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            return "[" + String.join(",", todas(c).keySet()) + "]";
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Reglas por proyecto", e);
            return "[]";
        }
    }

    /** Texto seguro entre comillas sencillas dentro de un script. */
    public static String paraScript(String t) {
        return t.replace("\\", "\\\\").replace("'", "\\'").replace("<", "\\u003C").replace("\r", " ").replace("\n", " ");
    }
}
