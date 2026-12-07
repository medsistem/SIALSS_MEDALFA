/*
 * Document   : ProyectoUsuario
 * Created on : 23/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Proyecto con el que trabaja el usuario, en lugar de un proyecto fijo en el código.
 * <ul>
 * <li>{@link #deSesion}: el proyecto del "Parámetro Facturación" del usuario (tb_parametrousuario.F_Proyecto, el mismo que
 * usa la facturación). Se guarda en la sesión ({@link #SESION}) y {@code ParametroCsrd} lo cambia al actualizar el
 * parámetro. Si el usuario no tiene parámetro: su proyecto de tb_usuarios (ProyectoCL) y, si tampoco, el primer
 * proyecto del catálogo.</li>
 * <li>{@link #elegido}: para consultas y reportes; el proyecto que eligió en el selector (parámetro {@code proyecto},
 * solo si existe en tb_proyectos) o, si no eligió, el de su parámetro.</li>
 * </ul>
 * Los JSP muestran el selector con {@code jspf/selectorProyecto.jspf}.
 */
public final class ProyectoUsuario {

    /** Atributo de sesión con el id del proyecto del parámetro del usuario. */
    public static final String SESION = "ProyectoParametro";
    /** Nombre del campo del selector (y del parámetro en las ligas de exportar). */
    public static final String PARAMETRO = "proyecto";

    public record Proyecto(int id, String nombre) {
    }

    private ProyectoUsuario() {
    }

    /** Proyecto del parámetro de facturación del usuario de la sesión. */
    public static int deSesion(HttpSession sesion) {
        Object guardado = sesion.getAttribute(SESION);
        if (guardado instanceof Integer id) {
            return id;
        }
        int id = buscar(sesion);
        sesion.setAttribute(SESION, id);
        return id;
    }

    /** Proyecto elegido en el selector de la consulta, o el del parámetro del usuario si no eligió uno válido. */
    public static int elegido(HttpServletRequest request) {
        String texto = request.getParameter(PARAMETRO);
        if (texto != null && texto.trim().matches("\\d{1,9}")) {
            int id = Integer.parseInt(texto.trim());
            for (Proyecto p : lista()) {
                if (p.id() == id) {
                    return id;
                }
            }
        }
        return deSesion(request.getSession());
    }

    /** Cambia el proyecto de la sesión (después de guardar el parámetro de facturación). */
    public static void guardar(HttpSession sesion, int id) {
        if (id > 0) {
            sesion.setAttribute(SESION, id);
        } else {
            sesion.removeAttribute(SESION);
        }
    }

    /** Catálogo de proyectos (tb_proyectos) ordenado por id. */
    public static List<Proyecto> lista() {
        List<Proyecto> lista = new ArrayList<>();
        try (Connection c = BaseDatos.GENERAL.conexion();
             PreparedStatement ps = c.prepareStatement("SELECT F_Id, F_DesProy FROM tb_proyectos ORDER BY F_Id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Proyecto(rs.getInt(1), rs.getString(2)));
            }
        } catch (SQLException e) {
            System.err.println("ProyectoUsuario.lista: " + e.getMessage());
        }
        return lista;
    }

    /** Nombre del proyecto, o "Proyecto N" si no está en el catálogo. */
    public static String nombre(int id) {
        for (Proyecto p : lista()) {
            if (p.id() == id) {
                return p.nombre();
            }
        }
        return "Proyecto " + id;
    }

    /** Texto seguro para HTML (nombres del catálogo). */
    public static String html(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static int buscar(HttpSession sesion) {
        Object usuario = sesion.getAttribute("nombre");
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            if (usuario != null) {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT PU.F_Proyecto FROM tb_parametrousuario PU INNER JOIN tb_proyectos P ON P.F_Id = PU.F_Proyecto"
                        + " WHERE PU.F_Usuario = ? ORDER BY PU.F_Date DESC LIMIT 1")) {
                    ps.setString(1, usuario.toString());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return rs.getInt(1);
                        }
                    }
                }
            }
            Object cl = sesion.getAttribute("ProyectoCL");
            if (cl != null && cl.toString().trim().matches("\\d{1,9}")) {
                try (PreparedStatement ps = c.prepareStatement("SELECT F_Id FROM tb_proyectos WHERE F_Id = ?")) {
                    ps.setInt(1, Integer.parseInt(cl.toString().trim()));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return rs.getInt(1);
                        }
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT MIN(F_Id) FROM tb_proyectos");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("ProyectoUsuario.buscar: " + e.getMessage());
        }
        return 1;
    }
}
