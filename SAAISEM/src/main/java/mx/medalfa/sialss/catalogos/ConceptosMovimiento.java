/*
 * Document   : ConceptosMovimiento
 * Created on : 22/12/2026
 * Author     : sistemas_cedis
 * Updated on : 22/12/2026
 */
package mx.medalfa.sialss.catalogos;

import java.util.Locale;

/**
 * Reglas del catálogo de conceptos de movimiento al inventario (tb_coninv, pantalla ConMov.jsp). La clave dice el tipo:
 * <ul>
 * <li>1 a 49: entradas</li>
 * <li>50 a 100: salidas</li>
 * <li>1000 en adelante: movimientos (redistribución y otros que entran y salen)</li>
 * </ul>
 * Las claves 101 a 999 no pertenecen a ningún tipo y no se dan de alta.
 */
public final class ConceptosMovimiento {

    /** Largo de tb_coninv.F_DesCon. */
    public static final int LARGO_DESCRIPCION = 60;

    private ConceptosMovimiento() {
    }

    public enum Tipo {
        ENTRADA("entradas", "Entradas", 1, 49),
        SALIDA("salidas", "Salidas", 50, 100),
        MOVIMIENTO("movimientos", "Movimientos", 1000, Integer.MAX_VALUE);

        /** Valor que viaja en la pantalla y en el JSON. */
        public final String codigo;
        public final String titulo;
        public final int desde;
        public final int hasta;

        Tipo(String codigo, String titulo, int desde, int hasta) {
            this.codigo = codigo;
            this.titulo = titulo;
            this.desde = desde;
            this.hasta = hasta;
        }

        public boolean contiene(int clave) {
            return clave >= desde && clave <= hasta;
        }

        /** "1 a 49", "50 a 100", "1000 en adelante". */
        public String rango() {
            return hasta == Integer.MAX_VALUE ? desde + " en adelante" : desde + " a " + hasta;
        }

        public static Tipo porCodigo(String codigo) {
            for (Tipo t : values()) {
                if (t.codigo.equals(codigo)) {
                    return t;
                }
            }
            return null;
        }
    }

    /** El tipo de esa clave, o null si está fuera de los rangos (0, negativos, 101 a 999). */
    public static Tipo tipo(int clave) {
        for (Tipo t : Tipo.values()) {
            if (t.contiene(clave)) {
                return t;
            }
        }
        return null;
    }

    /** Sin espacios de más y en mayúsculas, como se guarda. */
    public static String limpiar(String t) {
        return t == null ? "" : t.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    /**
     * Convierte la clave capturada a número.
     *
     * @return la clave, o null si no es un número entero positivo de hasta 9 dígitos
     */
    public static Integer clave(String texto) {
        String t = texto == null ? "" : texto.trim();
        if (!t.matches("[0-9]{1,9}")) {
            return null;
        }
        int n = Integer.parseInt(t);
        return n > 0 ? n : null;
    }

    /**
     * Revisa lo capturado antes de ir a la base: tipo elegido, clave dentro de su rango y descripción.
     *
     * @return el mensaje para el usuario, o null si está bien
     */
    public static String revisar(Tipo tipo, String claveTexto, String descripcion) {
        if (tipo == null) {
            return "Elija si el concepto es de entrada, salida o movimiento.";
        }
        Integer clave = clave(claveTexto);
        if (clave == null) {
            return "Escriba la clave: un número entero mayor que cero.";
        }
        if (!tipo.contiene(clave)) {
            Tipo otro = tipo(clave);
            return "La clave " + clave + " no es de " + tipo.codigo + " (claves " + tipo.rango() + ")"
                    + (otro == null ? ". Las claves 101 a 999 no se usan." : "; es de " + otro.codigo + ".");
        }
        if (descripcion.isEmpty()) {
            return "Escriba la descripción.";
        }
        if (descripcion.length() > LARGO_DESCRIPCION) {
            return "La descripción admite hasta " + LARGO_DESCRIPCION + " caracteres.";
        }
        if (!CatalogoSimple.permitido(descripcion)) {
            return "La descripción solo admite letras, números, espacios y . , - / ( ) &.";
        }
        return null;
    }
}
