/*
 * Document   : Entrada
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

/**
 * Validación de parámetros que entran a consultas armadas con texto (pantallas heredadas que todavía no usan
 * PreparedStatement). No sustituye a los parámetros de SQL, pero corta la inyección en los campos cuyo contenido
 * legítimo nunca lleva comillas ni signos de SQL (claves, códigos de barras, lotes, fechas, números).
 * <p>
 * Lo ideal es pasar esas consultas a PreparedStatement; mientras tanto, validar la entrada evita el ataque.
 */
public final class Entrada {

    /** Caracteres que permiten salir de una cadena SQL o encadenar otra instrucción. */
    private static final java.util.regex.Pattern PELIGRO =
            java.util.regex.Pattern.compile("['\"\\\\;]|--|/\\*|\\*/|\\x00");

    private Entrada() {
    }

    /** ¿El valor es seguro para ponerlo en una consulta de texto? (null y vacío lo son). */
    public static boolean seguro(String v) {
        return v == null || !PELIGRO.matcher(v).find();
    }

    /**
     * Revisa varios parámetros de la petición. Devuelve el nombre del primero que trae signos de SQL, o null si todos
     * están bien. El JSP puede entonces responder un error en lugar de ejecutar la consulta.
     */
    public static String revisar(jakarta.servlet.http.HttpServletRequest req, String... nombres) {
        for (String n : nombres) {
            if (!seguro(req.getParameter(n))) {
                return n;
            }
        }
        return null;
    }

    /**
     * Revisa TODOS los parámetros de la petición (útil en pantallas de captura con muchos campos de clave, lote, fecha
     * y cantidad). Devuelve el nombre del primero con signos de SQL, o null si todos están bien.
     */
    public static String revisarTodos(jakarta.servlet.http.HttpServletRequest req) {
        java.util.Enumeration<String> nombres = req.getParameterNames();
        while (nombres.hasMoreElements()) {
            String n = nombres.nextElement();
            String[] valores = req.getParameterValues(n);
            if (valores != null) {
                for (String v : valores) {
                    if (!seguro(v)) {
                        return n;
                    }
                }
            }
        }
        return null;
    }
}
