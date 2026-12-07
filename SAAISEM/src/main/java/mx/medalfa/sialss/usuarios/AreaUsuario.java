/*
 * Document   : AreaUsuario
 * Created on : 04/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.usuarios;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import mx.medalfa.sialss.config.ProyectoUsuario;

/**
 * Área del usuario de Almacén (tb_usuarios.F_Area, catálogo tb_area). Se elige en Nuevo Usuario y en Editar Usuario
 * (solo superusuario, ADMINISTRADOR y ADMIN ALMACEN). Decide, por ejemplo, quién ve el recordatorio de citas (RECIBO).
 */
public final class AreaUsuario {

    private AreaUsuario() {
    }

    /** El texto recibido como número de área (0 a 999), o null si no lo es. */
    static Integer numero(String valor) {
        if (valor == null || !valor.trim().matches("\\d{1,3}")) {
            return null;
        }
        return Integer.valueOf(valor.trim());
    }

    /** Número del área si existe en tb_area; null si viene vacía, no es número o no está en el catálogo. */
    public static Integer valida(Connection c, String valor) throws SQLException {
        Integer n = numero(valor);
        if (n == null) {
            return null;
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT F_IdArea FROM tb_area WHERE F_IdArea = ?")) {
            ps.setInt(1, n);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? n : null;
            }
        }
    }

    /** Opciones del select de áreas (orden alfabético), con la indicada elegida. */
    public static String opciones(Connection c, String seleccionada) throws SQLException {
        Integer sel = numero(seleccionada);
        StringBuilder sb = new StringBuilder();
        try (PreparedStatement ps = c.prepareStatement("SELECT F_IdArea, F_DesArea FROM tb_area ORDER BY F_DesArea");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt(1);
                sb.append("<option value=\"").append(id).append('"')
                        .append(sel != null && sel == id ? " selected" : "").append('>')
                        .append(ProyectoUsuario.html(rs.getString(2))).append("</option>");
            }
        }
        return sb.toString();
    }
}
