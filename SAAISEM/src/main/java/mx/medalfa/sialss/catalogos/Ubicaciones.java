/*
 * Document   : Ubicaciones
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.catalogos;

import java.io.Serializable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Reglas del catálogo de ubicaciones (tb_ubica), comunes a la pantalla {@link UbicacionesServlet} y a la carga por Excel
 * (cargas.CargaUbicaciones).
 * <ul>
 * <li>Clave (F_ClaUbi): obligatoria, hasta {@value #LARGO_CLAVE} caracteres (tb_factura.F_Ubicacion es varchar(20)),
 * solo letras, números, guion, guion bajo o punto. No cambia nunca y no se borra: la usan lotes, kardex y remisiones.</li>
 * <li>Descripción: vacía = la clave.</li>
 * <li>Tipo (tb_tipoubica) y bodega (tb_bodegas): obligatorios. Estatus (tb_ubicasts): vacío = 1 NORMAL.
 * Clasificación: 1 Recibo, 2 Almacén, 3 Surtido; vacía = 1.</li>
 * <li>Sección, posición en el mapa, nivel, letra y temporal: opcionales.</li>
 * </ul>
 * El código de barras (F_Cb) lo asigna la base.
 */
public final class Ubicaciones {

    public static final String PAGINA = "catalogoUbicaciones.jsp";
    public static final int LARGO_CLAVE = 20;
    public static final int LARGO_DESCRIPCION = 40;
    public static final int LARGO_SECCION = 10;
    public static final int LARGO_LETRA = 20;
    public static final int MAXIMO_POSICION = 999_999;
    public static final int MAXIMO_NIVEL = 255;
    public static final int ESTATUS_NORMAL = 1;
    public static final int CLASIFICACION_RECIBO = 1;
    /** F_Clasificacion (comentario de la columna en la base). */
    public static final Map<Integer, String> CLASIFICACIONES = clasificaciones();

    private static final Pattern CLAVE = Pattern.compile("[A-Za-z0-9_.\\-]+");
    private static final Pattern DECIMAL_CERO = Pattern.compile("^(-?\\d+)\\.0+$");

    private Ubicaciones() {
    }

    private static Map<Integer, String> clasificaciones() {
        Map<Integer, String> m = new LinkedHashMap<>();
        m.put(1, "RECIBO");
        m.put(2, "ALMACÉN");
        m.put(3, "SURTIDO");
        return java.util.Collections.unmodifiableMap(m);
    }

    /** Lo que se captura (pantalla o Excel), todo como texto. Los catálogos van por número. */
    public record Captura(String clave, String descripcion, String tipo, String bodega, String estatus, String clasificacion,
                          String seccion, String posicion, String nivel, String letra, String temporal) {
    }

    /** Una ubicación ya revisada. {@code cb} = 0 si aún no está en la base. */
    public record Ubicacion(String clave, String descripcion, int cb, int tipo, int bodega, int estatus, int clasificacion,
                            String seccion, Integer posicion, Integer nivel, String letra, boolean temporal) implements Serializable {
    }

    /** Catálogos ligados: número → nombre. */
    public record Catalogos(Map<Integer, String> tipos, Map<Integer, String> bodegas, Map<Integer, String> estatus) {
    }

    /**
     * Revisa la captura. Devuelve la ubicación, o null si hay errores (quedan en {@code mal}, en minúsculas y sin punto
     * final, para juntarlos con "; ").
     */
    public static Ubicacion revisar(Captura x, Catalogos cat, List<String> mal) {
        int antes = mal.size();
        String clave = limpio(x.clave());
        if (clave.isEmpty()) {
            mal.add("falta la clave de la ubicación");
        } else if (clave.length() > LARGO_CLAVE) {
            mal.add("la clave pasa de " + LARGO_CLAVE + " caracteres");
        } else if (!CLAVE.matcher(clave).matches()) {
            mal.add("la clave " + clave + " solo puede llevar letras, números, guion (-), guion bajo (_) o punto, sin espacios ni acentos");
        }
        String descripcion = limpio(x.descripcion());
        if (descripcion.isEmpty()) {
            descripcion = clave;
        }
        if (descripcion.length() > LARGO_DESCRIPCION) {
            mal.add("la descripción pasa de " + LARGO_DESCRIPCION + " caracteres");
        }
        Integer tipo = deCatalogo(x.tipo(), cat.tipos(), "el tipo de ubicación", null, mal);
        Integer bodega = deCatalogo(x.bodega(), cat.bodegas(), "la bodega", null, mal);
        Integer estatus = deCatalogo(x.estatus(), cat.estatus(), "el estatus", ESTATUS_NORMAL, mal);
        Integer clasificacion = deCatalogo(x.clasificacion(), CLASIFICACIONES, "la clasificación", CLASIFICACION_RECIBO, mal);
        String seccion = opcional(x.seccion(), LARGO_SECCION, "la sección", mal);
        Integer posicion = entero(x.posicion(), 0, MAXIMO_POSICION, "la posición", mal);
        Integer nivel = entero(x.nivel(), 0, MAXIMO_NIVEL, "el nivel", mal);
        String letra = opcional(x.letra(), LARGO_LETRA, "la letra", mal);
        Boolean temporal = siNo(x.temporal(), mal);
        if (mal.size() > antes) {
            return null;
        }
        return new Ubicacion(clave, descripcion, 0, tipo, bodega, estatus, clasificacion, seccion, posicion, nivel, letra, temporal);
    }

    /** Recorta y junta espacios. */
    static String limpio(String v) {
        return v == null ? "" : v.trim().replaceAll("\\s+", " ");
    }

    private static String opcional(String v, int largo, String nombre, List<String> mal) {
        String t = limpio(v);
        if (t.length() > largo) {
            mal.add(nombre + " pasa de " + largo + " caracteres");
        }
        return t.isEmpty() ? null : t;
    }

    /** "3" o "3.0" (Excel) → 3. */
    static String sinDecimalCero(String v) {
        String t = limpio(v);
        java.util.regex.Matcher m = DECIMAL_CERO.matcher(t);
        return m.matches() ? m.group(1) : t;
    }

    private static Integer entero(String v, int min, int max, String nombre, List<String> mal) {
        String t = sinDecimalCero(v);
        if (t.isEmpty()) {
            return null;
        }
        try {
            int n = Integer.parseInt(t);
            if (n >= min && n <= max) {
                return n;
            }
        } catch (NumberFormatException e) {
            // abajo
        }
        mal.add(nombre + " (" + t + ") debe ser un número entero de " + min + " a " + String.format(Locale.ROOT, "%,d", max));
        return null;
    }

    private static Integer deCatalogo(String v, Map<Integer, String> cat, String nombre, Integer porOmision, List<String> mal) {
        String t = sinDecimalCero(v);
        if (t.isEmpty()) {
            if (porOmision == null) {
                mal.add("falta " + nombre);
            }
            return porOmision;
        }
        try {
            int n = Integer.parseInt(t);
            if (cat.containsKey(n)) {
                return n;
            }
        } catch (NumberFormatException e) {
            // abajo
        }
        mal.add(nombre + " " + t + " no existe en su catálogo");
        return null;
    }

    /** Vacío, NO, N, 0 o FALSO = no; SÍ, SI, S, 1 o VERDADERO = sí. */
    static Boolean siNo(String v, List<String> mal) {
        String t = Normalizer.normalize(limpio(v), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
        switch (sinDecimalCero(t)) {
            case "", "NO", "N", "0", "FALSO", "FALSE" -> {
                return false;
            }
            case "SI", "S", "1", "VERDADERO", "TRUE" -> {
                return true;
            }
            default -> {
                mal.add("temporal (" + limpio(v) + ") debe ser SÍ o NO");
                return null;
            }
        }
    }

    // ---------------------------------------------------------------- base de datos

    public static Catalogos catalogos(Connection c) throws SQLException {
        return new Catalogos(mapa(c, "SELECT F_IdTipoUbica, F_Tipo FROM tb_tipoubica ORDER BY F_IdTipoUbica"),
                mapa(c, "SELECT Id_Bodega, Nombre_Bodega FROM tb_bodegas ORDER BY Id_Bodega"),
                mapa(c, "SELECT Id_Sts_ubica, Desc_Sts FROM tb_ubicasts ORDER BY Id_Sts_ubica"));
    }

    private static Map<Integer, String> mapa(Connection c, String sql) throws SQLException {
        Map<Integer, String> m = new LinkedHashMap<>();
        for (Fila f : Consultas.lista(c, sql)) {
            m.put(f.entero(1), f.get(2) == null ? "" : f.get(2).trim());
        }
        return m;
    }

    static final String COLUMNAS = "F_ClaUbi, F_DesUbi, F_Cb, IFNULL(F_Tipo, 0), IFNULL(Id_Bodega, 0), Estatus, "
            + "IFNULL(F_Clasificacion, 0), seccion, ubicacion_mapa, nivel, letra, IFNULL(es_temporal, 0)";

    static Ubicacion deFila(Fila f) {
        return new Ubicacion(f.get(1), f.get(2), f.entero(3), f.entero(4), f.entero(5), f.entero(6), f.entero(7),
                vacioNulo(f.get(8)), numero(f.get(9)), numero(f.get(10)), vacioNulo(f.get(11)), !"0".equals(f.get(12)));
    }

    private static String vacioNulo(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    private static Integer numero(String v) {
        return v == null || v.isBlank() ? null : Integer.valueOf(v.trim());
    }

    public static List<Ubicacion> lista(Connection c) throws SQLException {
        List<Ubicacion> l = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT " + COLUMNAS + " FROM tb_ubica ORDER BY F_ClaUbi")) {
            l.add(deFila(f));
        }
        return l;
    }

    /** La ubicación con esa clave (sin distinguir mayúsculas, como la llave), bloqueada hasta el commit; o null. */
    static Ubicacion buscarParaCambiar(Connection c, String clave) throws SQLException {
        List<Fila> f = Consultas.lista(c, "SELECT " + COLUMNAS + " FROM tb_ubica WHERE F_ClaUbi = ? FOR UPDATE", clave);
        return f.isEmpty() ? null : deFila(f.get(0));
    }

    /** INSERT con columnas nombradas. */
    public static void insertar(Connection c, List<Ubicacion> nuevas) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_ubica (F_ClaUbi, F_DesUbi, F_Tipo, Id_Bodega, Estatus, "
                + "F_Clasificacion, seccion, ubicacion_mapa, nivel, letra, es_temporal) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            for (Ubicacion u : nuevas) {
                Consultas.asignar(ps, new Object[]{u.clave(), u.descripcion(), u.tipo(), u.bodega(), u.estatus(), u.clasificacion(),
                        u.seccion(), u.posicion(), u.nivel(), u.letra(), u.temporal() ? 1 : 0});
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Cambia todo menos la clave y el código de barras. */
    static int actualizar(Connection c, Ubicacion u) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE tb_ubica SET F_DesUbi = ?, F_Tipo = ?, Id_Bodega = ?, Estatus = ?, "
                + "F_Clasificacion = ?, seccion = ?, ubicacion_mapa = ?, nivel = ?, letra = ?, es_temporal = ? WHERE F_ClaUbi = ?")) {
            Consultas.asignar(ps, new Object[]{u.descripcion(), u.tipo(), u.bodega(), u.estatus(), u.clasificacion(), u.seccion(),
                    u.posicion(), u.nivel(), u.letra(), u.temporal() ? 1 : 0, u.clave()});
            return ps.executeUpdate();
        }
    }

    /** Lotes con existencia en la ubicación (aviso al suspenderla). */
    static int lotesConExistencia(Connection c, String clave) throws SQLException {
        return Consultas.lista(c, "SELECT COUNT(*) FROM tb_lote WHERE F_Ubica = ? AND F_ExiLot > 0", clave).get(0).entero(1);
    }

    /** Texto de los campos que cambian, para el log: "estatus 1 → 0; letra L1 → L2". */
    static String diferencias(Ubicacion a, Ubicacion b) {
        List<String> d = new ArrayList<>();
        dif(d, "descripción", a.descripcion(), b.descripcion());
        dif(d, "tipo", a.tipo(), b.tipo());
        dif(d, "bodega", a.bodega(), b.bodega());
        dif(d, "estatus", a.estatus(), b.estatus());
        dif(d, "clasificación", a.clasificacion(), b.clasificacion());
        dif(d, "sección", a.seccion(), b.seccion());
        dif(d, "posición", a.posicion(), b.posicion());
        dif(d, "nivel", a.nivel(), b.nivel());
        dif(d, "letra", a.letra(), b.letra());
        dif(d, "temporal", a.temporal(), b.temporal());
        return String.join("; ", d);
    }

    private static void dif(List<String> d, String nombre, Object a, Object b) {
        if (!java.util.Objects.equals(a, b)) {
            d.add(nombre + " " + (a == null ? "(vacío)" : a) + " → " + (b == null ? "(vacío)" : b));
        }
    }
}
