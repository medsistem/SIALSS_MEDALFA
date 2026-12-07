/*
 * Document   : Html
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

/**
 * Escapa texto antes de ponerlo en una página, para que un valor que venga del usuario (por ejemplo un parámetro de la
 * URL) no se interprete como HTML o JavaScript (ataque XSS reflejado). Usar siempre que se escriba en la página algo
 * que no controla el sistema: {@code <%= Html.escapar(request.getParameter("x")) %>}.
 */
public final class Html {

    private Html() {
    }

    /** El texto con los caracteres de HTML convertidos a entidades. null se vuelve cadena vacía. */
    public static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(texto.length() + 16);
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                case '/' -> sb.append("&#47;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
