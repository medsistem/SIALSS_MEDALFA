/*
 * Document   : EstatusUsuario
 * Created on : 01/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.usuarios;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Estatus de los usuarios (tb_usuarios.F_Status, catálogo tb_estatus_usuario de despliegue/usuarios_unificar.sql).
 * Solo ACTIVO inicia sesión; las altas nuevas quedan en ACTIVO.
 */
public final class EstatusUsuario {

    public static final String ACTIVO = "A";
    public static final String SUSPENDIDO = "S";

    /** Código → descripción, en el orden en que se ofrecen. */
    public static final Map<String, String> TODOS;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("A", "Activo");
        m.put("S", "Suspendido");
        m.put("B", "Baja");
        m.put("V", "Vacaciones");
        m.put("R", "Revisión");
        TODOS = java.util.Collections.unmodifiableMap(m);
    }

    private EstatusUsuario() {
    }

    public static boolean valido(String codigo) {
        return codigo != null && TODOS.containsKey(codigo);
    }

    /** Descripción para mostrar ("Activo", "Vacaciones"…); el código tal cual si no está en el catálogo. */
    public static String descripcion(String codigo) {
        return codigo == null ? "" : TODOS.getOrDefault(codigo, codigo);
    }

    /** Opciones HTML (&lt;option&gt;) con {@code actual} seleccionado. */
    public static String opciones(String actual) {
        StringBuilder sb = new StringBuilder();
        TODOS.forEach((k, v) -> sb.append("<option value=\"").append(k).append('"')
                .append(k.equals(actual) ? " selected" : "").append('>').append(v).append("</option>"));
        return sb.toString();
    }
}
