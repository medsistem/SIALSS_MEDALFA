/*
 * Document   : Catalogo
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.cargas;

import java.sql.Connection;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Catálogo (número y nombre) de una columna de las cargas por Excel. La plantilla ofrece la lista "número - nombre" y
 * la carga acepta cualquiera de las tres formas: el número ("2504"), el nombre ("MEDICAMENTO", sin importar acentos,
 * mayúsculas ni espacios) o la opción de la lista ("2504 - MEDICAMENTO"). {@link #normalizar} cambia la celda por el
 * número antes de validar, así cada carga sigue revisando el número como siempre; lo que no se reconoce se deja tal
 * cual para que la carga diga que no existe.
 */
public final class Catalogo {

    /** Separador entre número y nombre en la lista de la plantilla. */
    public static final String SEPARADOR = " - ";
    private static final Pattern OPCION = Pattern.compile("^(.+?)\\s+-\\s+.*$");

    private final Map<String, String> nombrePorId = new LinkedHashMap<>();
    private final Map<String, String> idPorClave = new HashMap<>();
    private final Map<String, String> idPorNombre = new HashMap<>();
    private final Set<String> nombresRepetidos = new HashSet<>();

    /** Filas (número, nombre), como las de {@link Consultas#lista}. */
    public Catalogo(List<Fila> filas) {
        for (Fila f : filas) {
            agregar(f.get(1), f.get(2));
        }
    }

    /** Catálogo desde pares número → nombre (pruebas). */
    static Catalogo de(Map<String, String> pares) {
        Catalogo c = new Catalogo(List.of());
        pares.forEach(c::agregar);
        return c;
    }

    private void agregar(String numero, String nombreCrudo) {
        String id = numero == null ? "" : numero.trim();
        if (id.isEmpty()) {
            return;
        }
        String nombre = nombreCrudo == null ? "" : nombreCrudo.trim();
        nombrePorId.putIfAbsent(id, nombre);
        idPorClave.putIfAbsent(clave(id), id);
        String n = clave(nombre);
        if (!n.isEmpty()) {
            String otro = idPorNombre.putIfAbsent(n, id);
            if (otro != null && !otro.equals(id)) {
                nombresRepetidos.add(n);
            }
        }
    }

    /** {@code sql} con dos columnas: número y nombre. */
    public static Catalogo de(Connection c, String sql) throws SQLException {
        return new Catalogo(Consultas.lista(c, sql));
    }

    /** "2504 - MEDICAMENTO"; solo el número si no hay nombre. */
    public static String opcion(String id, String nombre) {
        return nombre == null || nombre.isBlank() ? id : id + SEPARADOR + nombre.trim();
    }

    /** La opción de la lista para un número; el mismo valor si no está en el catálogo. */
    public String opcion(String id) {
        String n = nombrePorId.get(id);
        return n == null ? id : opcion(id, n);
    }

    /** Opciones "número - nombre" en el orden de la consulta. */
    public List<String> opciones() {
        List<String> r = new ArrayList<>();
        nombrePorId.forEach((id, nombre) -> r.add(opcion(id, nombre)));
        return r;
    }

    /**
     * Número del catálogo para lo que trae la celda (número, "número - nombre" o nombre). Null si está vacía, no
     * existe o el nombre está en más de un número (entonces hay que escribir el número).
     */
    public String id(String valor) {
        return id(valor, true);
    }

    private String id(String valor, boolean porNombre) {
        String v = valor == null ? "" : Excel.sinDecimalCero(valor.trim().replaceAll("\\s+", " "));
        if (v.isEmpty()) {
            return null;
        }
        String id = idPorClave.get(clave(v));
        if (id != null) {
            return id;
        }
        Matcher m = OPCION.matcher(v);
        if (m.matches()) {
            id = idPorClave.get(clave(Excel.sinDecimalCero(m.group(1).trim())));
            if (id != null) {
                return id;
            }
        }
        if (!porNombre) {
            return null;
        }
        String n = clave(v);
        return nombresRepetidos.contains(n) ? null : idPorNombre.get(n);
    }

    /** Cambia la columna {@code columna} de cada renglón por el número, si se reconoce. */
    public void normalizar(List<Excel.Renglon> renglones, int columna) {
        for (Excel.Renglon r : renglones) {
            String id = id(r.v()[columna]);
            if (id != null) {
                r.v()[columna] = id;
            }
        }
    }

    /**
     * Solo número o "número - nombre" → número; el nombre suelto se deja para la carga (por ejemplo el modelo, que por
     * nombre se busca dentro de la marca del renglón).
     */
    public void normalizarNumeros(List<Excel.Renglon> renglones, int columna) {
        for (Excel.Renglon r : renglones) {
            String id = id(r.v()[columna], false);
            if (id != null) {
                r.v()[columna] = id;
            }
        }
    }

    /** Igual que {@link #normalizar}, para una columna con varios valores separados por coma o punto y coma. */
    public void normalizarVarios(List<Excel.Renglon> renglones, int columna) {
        for (Excel.Renglon r : renglones) {
            r.v()[columna] = varios(r.v()[columna]);
        }
    }

    /** "1 - Proyecto_Mdf, IMSS Anestesia" → "1,4". Lo que no se reconoce se deja como venía. */
    String varios(String valor) {
        if (valor == null || valor.isBlank()) {
            return valor;
        }
        if (!valor.contains(",") && !valor.contains(";")) {
            String uno = id(valor);
            return uno != null ? uno : valor;
        }
        List<String> r = new ArrayList<>();
        for (String parte : valor.split("[,;]")) {
            String p = parte.trim();
            if (!p.isEmpty()) {
                String id = id(p);
                r.add(id != null ? id : p);
            }
        }
        return String.join(",", r);
    }

    /** Mayúsculas, sin acentos y con un solo espacio. */
    static String clave(String v) {
        String t = Normalizer.normalize(v == null ? "" : v, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return t.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }
}
