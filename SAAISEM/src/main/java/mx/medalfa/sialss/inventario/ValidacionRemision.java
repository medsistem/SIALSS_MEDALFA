/*
 * Document   : ValidacionRemision
 * Created on : 02/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Validación de orden de compra, remisión y proveedor de la Entrada manual (como "Validar OC" de SIALSS IMSS):
 * <ul>
 * <li>OC nueva, o remisión nueva de una OC ya recibida con el mismo proveedor: se captura sin más.</li>
 * <li>Remisión ya ingresada (en la misma OC o en otra) o proveedor distinto al de la OC: pide el PIN de un
 * autorizador (perfiles 100, 1 y 5 con PIN). La autorización se guarda en tb_autoriza_remision y en la sesión.</li>
 * </ul>
 * La revisan la pantalla ({@link ValidaRemisionServlet}) y el guardado ({@code Altas}), que no deja capturar sin ella.
 */
public final class ValidacionRemision {

    private static final Logger LOG = Logger.getLogger(ValidacionRemision.class.getName());
    static final String AUTORIZADAS = "sialss.remisionesAutorizadas";
    /** Perfiles que pueden autorizar con su PIN. */
    public static final List<String> PERFILES_AUTORIZAN = List.of("100", "1", "5");

    public record Resultado(boolean completo, boolean requierePin, String motivo, String mensaje) {
    }

    private ValidacionRemision() {
    }

    static String limpio(String t) {
        return t == null ? "" : t.trim();
    }

    public static Resultado evaluar(Connection c, String orden, String remision, String proveedor) throws SQLException {
        orden = limpio(orden);
        remision = limpio(remision);
        proveedor = limpio(proveedor);
        if (orden.isEmpty() || remision.isEmpty() || proveedor.isEmpty()) {
            return new Resultado(false, false, "FALTAN", "Capture el folio de remisión, la orden de compra y el proveedor.");
        }
        boolean ocExiste = false, proveedorDistinto = false;
        String remisionEnOtraOc = null;
        boolean remisionEnMismaOc = false;
        for (Fila f : Consultas.lista(c, "SELECT F_OrdCom, F_FolRemi, IFNULL(F_ProVee, '') FROM tb_compra "
                + "WHERE F_OrdCom = ? OR F_FolRemi = ? GROUP BY F_OrdCom, F_FolRemi, F_ProVee LIMIT 500", orden, remision)) {
            boolean mismaOc = orden.equalsIgnoreCase(f.get(1));
            boolean mismaRemision = remision.equalsIgnoreCase(f.get(2));
            if (mismaOc) {
                ocExiste = true;
                if (!proveedor.equals(f.get(3))) {
                    proveedorDistinto = true;
                }
            }
            if (mismaRemision) {
                if (mismaOc) {
                    remisionEnMismaOc = true;
                } else if (remisionEnOtraOc == null) {
                    remisionEnOtraOc = f.get(1);
                }
            }
        }
        // Proveedor de la orden de compra registrada (tb_pedido_sialss), aunque todavía no tenga entradas.
        for (Fila f : Consultas.lista(c, "SELECT DISTINCT F_Provee FROM tb_pedido_sialss WHERE F_NoCompra = ? LIMIT 5", orden)) {
            if (!proveedor.equals(limpio(f.get(1)))) {
                proveedorDistinto = true;
            }
        }
        if (remisionEnMismaOc) {
            return new Resultado(true, true, "REMISION_REPETIDA",
                    "La remisión " + remision + " ya se ingresó en la orden de compra " + orden + ". Se requiere el PIN de un autorizador.");
        }
        if (remisionEnOtraOc != null) {
            return new Resultado(true, true, "REMISION_OTRA_OC",
                    "La remisión " + remision + " ya se ingresó con otra orden de compra (" + remisionEnOtraOc + "). Se requiere el PIN de un autorizador.");
        }
        if (proveedorDistinto) {
            return new Resultado(true, true, "PROVEEDOR_DISTINTO",
                    "El proveedor no es el de la orden de compra " + orden + ". Se requiere el PIN de un autorizador.");
        }
        return new Resultado(true, false, ocExiste ? "REMISION_NUEVA" : "OC_NUEVA",
                ocExiste ? "Remisión nueva para la orden de compra " + orden + "." : "Orden de compra nueva: " + orden + ".");
    }

    static String llave(String orden, String remision, String proveedor) {
        return limpio(orden).toUpperCase() + "|" + limpio(remision).toUpperCase() + "|" + limpio(proveedor);
    }

    @SuppressWarnings("unchecked")
    public static boolean autorizada(HttpSession s, String orden, String remision, String proveedor) {
        Object o = s == null ? null : s.getAttribute(AUTORIZADAS);
        return o instanceof Set<?> set && set.contains(llave(orden, remision, proveedor));
    }

    @SuppressWarnings("unchecked")
    static void marcarAutorizada(HttpSession s, String orden, String remision, String proveedor) {
        Object o = s.getAttribute(AUTORIZADAS);
        Set<String> set = o instanceof Set<?> ? (Set<String>) o : new HashSet<>();
        set.add(llave(orden, remision, proveedor));
        s.setAttribute(AUTORIZADAS, set);
    }

    static void registrar(Connection c, String orden, String remision, String proveedor, String motivo, int idAutoriza,
            String usuario) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_autoriza_remision (F_OrdCom, F_FolRemi, F_Provee, "
                + "F_Motivo, F_IdAutoriza, F_Usuario) VALUES (?, ?, ?, ?, ?, ?)")) {
            Consultas.asignar(ps, limpio(orden), limpio(remision), limpio(proveedor), motivo, idAutoriza, usuario);
            ps.executeUpdate();
        }
    }

    /**
     * Para el guardado (Altas): mensaje si la remisión necesita autorización y no la tiene; null si se puede capturar.
     * Si la base no tiene las tablas o falla la consulta, no detiene la captura (se registra en el log).
     */
    public static String bloqueo(HttpServletRequest req) {
        String orden = req.getParameter("orden"), remision = req.getParameter("folio_remi"), proveedor = req.getParameter("provee");
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            Resultado r = evaluar(c, orden, remision, proveedor);
            if (r.requierePin() && !autorizada(req.getSession(false), orden, remision, proveedor)) {
                return r.mensaje() + " Valide con el PIN antes de capturar.";
            }
            return null;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Validación de remisión", e);
            return null;
        }
    }
}
