/*
 * Document   : InventarioFisico
 * Created on : 08/12/2026
 * Author     : sistemas_cedis
 * Updated on : 08/12/2026
 */
package mx.medalfa.sialss.inventario.fisico;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;
import mx.medalfa.sialss.inventario.Folios;

/**
 * Inventario físico y cíclico del almacén (tablas tb_inv_fisico, tb_inv_fisico_ubica y tb_inv_fisico_lote, script
 * despliegue/inventario_fisico.sql).
 * <ol>
 *   <li><b>Planeación</b>: se eligen las ubicaciones (todo el almacén, prefijos, claves, clases ABC o al azar) y se
 *       congela la existencia de cada lote con existencia en ellas (F_ExiSistema). Una ubicación no puede estar en dos
 *       inventarios abiertos.</li>
 *   <li><b>Conteo a ciegas</b>: el contador no ve la existencia. Al terminar una ubicación, lo que no contó vale 0 y lo
 *       que contó sin estar en el sistema queda como "encontrado". Si un renglón pasa la tolerancia, la ubicación pide
 *       un segundo conteo completo hecho por otra persona.</li>
 *   <li><b>Revisión</b>: si la existencia de un lote cambió después de congelarla (o llegó un lote nuevo a la
 *       ubicación), la ubicación se marca y se debe volver a contar ("reconteo") antes de ajustar.</li>
 *   <li><b>Ajuste</b>: con el permiso INV_AUTORIZA_AJUSTE, motivo y contraseña; un documento (tb_indice.F_IndMov),
 *       entrada 13 por los sobrantes y salida 68 por los faltantes, todo en una transacción.</li>
 * </ol>
 */
public final class InventarioFisico {

    /** Lo que pide la pantalla de planeación. {@code filtro} ya separado; {@code azar} solo para el criterio AZAR. */
    public record Plan(String criterio, List<String> filtro, Integer proyecto, String descripcion, LocalDate fecha,
                       int tolerancia, int azar, boolean soloVencidas) {
    }

    /** Ubicaciones que tomaría el plan, las que se omiten por estar en otro inventario abierto y lo que se congelaría. */
    public record Vista(List<String> ubicaciones, List<String> enOtroInventario, int lotes, long piezas) {
    }

    /** Un renglón capturado en el conteo: folio de lote (tb_lote.F_FolLot) y piezas. */
    public record Conteo(int folio, int cantidad) {
    }

    private static final int BLOQUE = 500;

    private InventarioFisico() {
    }

    /* ================================================================== planeación */

    public static Vista previsualizar(Connection c, Plan p) throws SQLException {
        List<String> candidatas = candidatas(c, p);
        List<String> ocupadas = new ArrayList<>();
        List<String> libres = new ArrayList<>();
        Map<String, Boolean> abiertas = ubicacionesAbiertas(c);
        for (String u : candidatas) {
            (abiertas.containsKey(u.toUpperCase()) ? ocupadas : libres).add(u);
        }
        int lotes = 0;
        long piezas = 0;
        for (List<String> b : bloques(libres)) {
            List<Fila> f = Consultas.lista(c, "SELECT COUNT(*), IFNULL(SUM(F_ExiLot), 0) FROM tb_lote WHERE F_ExiLot > 0 AND F_Ubica IN ("
                    + Consultas.marcas(b.size()) + ")", b);
            lotes += f.get(0).entero(1);
            piezas += Long.parseLong(f.get(0).get(2));
        }
        return new Vista(libres, ocupadas, lotes, piezas);
    }

    /** Crea el inventario y congela la existencia. Devuelve el número de inventario. */
    public static int crear(Connection c, Plan p, String usuario) throws SQLException {
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            // Bloquea los inventarios abiertos para que dos planeaciones al mismo tiempo no tomen la misma ubicación.
            Consultas.lista(c, "SELECT F_IdInv FROM tb_inv_fisico WHERE F_Estatus = ? FOR UPDATE", ReglasInventario.ABIERTO);
            Vista v = previsualizar(c, p);
            if (v.ubicaciones().isEmpty()) {
                throw ErrorBase.rechazo(v.enOtroInventario().isEmpty()
                        ? "El criterio no da ninguna ubicación con existencia: no se creó el inventario."
                        : "Todas las ubicaciones del criterio ya están en otro inventario abierto: no se creó el inventario.");
            }
            if (v.ubicaciones().size() > ReglasInventario.MAX_UBICACIONES) {
                throw ErrorBase.rechazo("El criterio da " + v.ubicaciones().size() + " ubicaciones; el máximo por inventario es "
                        + ReglasInventario.MAX_UBICACIONES + ". Divídalo por zonas (criterio Ubicación).");
            }
            int id;
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_inv_fisico (F_Tipo, F_Criterio, F_Filtro, F_Proyecto, "
                    + "F_Descripcion, F_FecProg, F_Tolerancia, F_UsuAlta) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, ReglasInventario.tipo(p.criterio()));
                ps.setString(2, p.criterio());
                ps.setString(3, descripcionFiltro(p));
                ps.setObject(4, p.proyecto());
                ps.setString(5, p.descripcion().trim());
                ps.setObject(6, p.fecha());
                ps.setInt(7, p.tolerancia());
                ps.setString(8, usuario);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    rs.next();
                    id = rs.getInt(1);
                }
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_inv_fisico_ubica (F_IdInv, F_ClaUbi) VALUES (?, ?)")) {
                for (String u : v.ubicaciones()) {
                    ps.setInt(1, id);
                    ps.setString(2, u);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            for (List<String> b : bloques(v.ubicaciones())) {
                congelar(c, id, b);
            }
            c.commit();
            return id;
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
    }

    /** Copia la existencia actual de las ubicaciones a tb_inv_fisico_lote. */
    private static void congelar(Connection c, int id, List<String> ubicaciones) throws SQLException {
        List<Object> params = new ArrayList<>();
        params.add(id);
        params.addAll(ubicaciones);
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_inv_fisico_lote (F_IdInv, F_ClaUbi, F_IdLote, F_ClaPro, "
                + "F_ClaLot, F_FecCad, F_FolLot, F_Proyecto, F_ExiSistema) "
                + "SELECT ?, l.F_Ubica, l.F_IdLote, l.F_ClaPro, l.F_ClaLot, l.F_FecCad, l.F_FolLot, l.F_Proyecto, l.F_ExiLot "
                + "FROM tb_lote l WHERE l.F_ExiLot > 0 AND l.F_Ubica IN (" + Consultas.marcas(ubicaciones.size()) + ")")) {
            Consultas.asignar(ps, params.toArray());
            ps.executeUpdate();
        }
    }

    /** Ubicaciones que da el criterio, sin quitar las ocupadas. */
    static List<String> candidatas(Connection c, Plan p) throws SQLException {
        String proyecto = p.proyecto() == null ? "" : " AND l.F_Proyecto = ?";
        List<Object> params = new ArrayList<>();
        String sql;
        switch (p.criterio()) {
            case "TODO" -> sql = "SELECT DISTINCT l.F_Ubica FROM tb_lote l WHERE l.F_ExiLot > 0" + proyecto;
            case "UBICACION" -> {
                StringBuilder w = new StringBuilder();
                for (String f : p.filtro()) {
                    w.append(w.length() == 0 ? "" : " OR ").append("u.F_ClaUbi LIKE ? OR u.F_DesUbi LIKE ?");
                    params.add(ReglasInventario.prefijoLike(f));
                    params.add(ReglasInventario.prefijoLike(f));
                }
                // Por zona se cuentan también las ubicaciones vacías: así se encuentra lo que está fuera de su lugar.
                sql = "SELECT u.F_ClaUbi FROM tb_ubica u WHERE IFNULL(u.Estatus, 1) = 1 AND (" + w + ")";
            }
            case "CLAVE" -> {
                sql = "SELECT DISTINCT l.F_Ubica FROM tb_lote l WHERE l.F_ExiLot > 0 AND l.F_ClaPro IN ("
                        + Consultas.marcas(p.filtro().size()) + ")" + proyecto;
                params.addAll(p.filtro());
            }
            case "ABC" -> {
                List<String> claves = new ArrayList<>();
                for (Map<String, Object> f : abc(c, p.proyecto(), LocalDate.now())) {
                    if (p.filtro().contains(String.valueOf(f.get("clase"))) && (!p.soloVencidas() || Boolean.TRUE.equals(f.get("vencido")))) {
                        claves.add((String) f.get("clave"));
                    }
                }
                if (claves.isEmpty()) {
                    return new ArrayList<>();
                }
                List<String> r = new ArrayList<>();
                for (List<String> b : bloques(claves)) {
                    List<Object> pb = new ArrayList<>(b);
                    if (p.proyecto() != null) {
                        pb.add(p.proyecto());
                    }
                    for (Fila f : Consultas.lista(c, "SELECT DISTINCT l.F_Ubica FROM tb_lote l WHERE l.F_ExiLot > 0 AND l.F_ClaPro IN ("
                            + Consultas.marcas(b.size()) + ")" + proyecto, pb)) {
                        if (!r.contains(f.get(1))) {
                            r.add(f.get(1));
                        }
                    }
                }
                r.sort(String::compareTo);
                return r;
            }
            case "AZAR" -> sql = "SELECT u.F_Ubica FROM (SELECT DISTINCT l.F_Ubica FROM tb_lote l WHERE l.F_ExiLot > 0" + proyecto
                    + " AND l.F_Ubica NOT IN (SELECT iu.F_ClaUbi FROM tb_inv_fisico_ubica iu JOIN tb_inv_fisico i "
                    + "ON i.F_IdInv = iu.F_IdInv WHERE i.F_Estatus = 'ABIERTO')) u ORDER BY RAND() LIMIT " + p.azar();
            default -> throw new IllegalArgumentException("Criterio no válido");
        }
        if (p.proyecto() != null && !p.criterio().equals("UBICACION")) {
            params.add(p.proyecto());
        }
        List<String> r = new ArrayList<>();
        for (Fila f : Consultas.lista(c, sql + (p.criterio().equals("AZAR") ? "" : " ORDER BY 1"), params)) {
            r.add(f.get(1));
        }
        if (p.criterio().equals("AZAR")) {
            r.sort(String::compareTo);
        }
        return r;
    }

    private static Map<String, Boolean> ubicacionesAbiertas(Connection c) throws SQLException {
        Map<String, Boolean> r = new HashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT iu.F_ClaUbi FROM tb_inv_fisico_ubica iu JOIN tb_inv_fisico i ON i.F_IdInv = iu.F_IdInv "
                + "WHERE i.F_Estatus = ?", ReglasInventario.ABIERTO)) {
            r.put(f.get(1).toUpperCase(), Boolean.TRUE);
        }
        return r;
    }

    private static String descripcionFiltro(Plan p) {
        String f = switch (p.criterio()) {
            case "TODO" -> "Todo el almacén";
            case "UBICACION" -> "Ubicaciones: " + String.join(", ", p.filtro());
            case "CLAVE" -> "Claves: " + String.join(", ", p.filtro());
            case "ABC" -> "Clases " + String.join(", ", p.filtro()) + (p.soloVencidas() ? " (solo las que ya toca contar)" : "");
            case "AZAR" -> p.azar() + " ubicaciones al azar";
            default -> "";
        };
        return f.length() > 500 ? f.substring(0, 497) + "..." : f;
    }

    /**
     * Clasificación ABC de las claves con existencia (del proyecto, si se da): piezas que salieron en los últimos 180
     * días (sin ajustes, transferencias ni redistribución), clase, último inventario ajustado y si ya toca contarla.
     */
    public static List<Map<String, Object>> abc(Connection c, Integer proyecto, LocalDate hoy) throws SQLException {
        Map<String, String> descripcion = new LinkedHashMap<>();
        Map<String, Long> existencia = new HashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT l.F_ClaPro, MAX(m.F_DesPro), SUM(l.F_ExiLot) FROM tb_lote l "
                + "JOIN tb_medica m ON m.F_ClaPro = l.F_ClaPro WHERE l.F_ExiLot > 0" + (proyecto == null ? "" : " AND l.F_Proyecto = ?")
                + " GROUP BY l.F_ClaPro", proyecto == null ? new Object[0] : new Object[]{proyecto})) {
            descripcion.put(f.get(1), f.get(2));
            existencia.put(f.get(1), Long.parseLong(f.get(3)));
        }
        Map<String, Long> salidas = new HashMap<>();
        for (String clave : descripcion.keySet()) {
            salidas.put(clave, 0L);
        }
        if (!descripcion.isEmpty()) {
            List<Object> params = new ArrayList<>(ReglasInventario.SALIDAS_SIN_ROTACION);
            params.add(ReglasInventario.DIAS_ROTACION);
            for (Fila f : Consultas.lista(c, "SELECT F_ProMov, SUM(F_CantMov) FROM tb_movinv WHERE F_SigMov = -1 AND F_ConMov NOT IN ("
                    + Consultas.marcas(ReglasInventario.SALIDAS_SIN_ROTACION.size()) + ") AND F_FecMov >= CURDATE() - INTERVAL ? DAY "
                    + "GROUP BY F_ProMov", params)) {
                if (salidas.containsKey(f.get(1))) {
                    salidas.put(f.get(1), Long.parseLong(f.get(2)));
                }
            }
        }
        Map<String, LocalDate> ultimo = new HashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT r.F_ClaPro, DATE(MAX(i.F_FecCierre)) FROM tb_inv_fisico_lote r "
                + "JOIN tb_inv_fisico i ON i.F_IdInv = r.F_IdInv WHERE i.F_Estatus = ? GROUP BY r.F_ClaPro", ReglasInventario.AJUSTADO)) {
            if (f.get(2) != null) {
                ultimo.put(f.get(1), LocalDate.parse(f.get(2)));
            }
        }
        List<Map<String, Object>> r = new ArrayList<>();
        for (Map.Entry<String, Character> e : ReglasInventario.clasificarAbc(salidas).entrySet()) {
            String clave = e.getKey();
            char clase = e.getValue();
            LocalDate u = ultimo.get(clave);
            LocalDate vence = ReglasInventario.vence(clase, u);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("clave", clave);
            m.put("descripcion", descripcion.get(clave));
            m.put("existencia", existencia.get(clave));
            m.put("salidas", salidas.get(clave));
            m.put("clase", String.valueOf(clase));
            m.put("frecuencia", ReglasInventario.frecuenciaDias(clase));
            m.put("ultimoConteo", u == null ? "" : fecha(u));
            m.put("vence", vence == null ? "Ya" : fecha(vence));
            m.put("vencido", ReglasInventario.vencido(clase, u, hoy));
            r.add(m);
        }
        return r;
    }

    /** Asigna (o quita, con contador vacío) el contador de las ubicaciones pendientes, todas o las del prefijo. */
    public static int asignar(Connection c, int id, String contador, String prefijo) throws SQLException {
        abierto(c, id, false);
        String quien = contador == null || contador.isBlank() ? null : contador.trim();
        if (quien != null && Consultas.lista(c, "SELECT 1 FROM tb_usuarios WHERE F_Usu = ? AND F_Status = 'A'", quien).isEmpty()) {
            throw ErrorBase.rechazo("El usuario " + quien + " no existe o no está activo.");
        }
        String p = prefijo == null ? "" : prefijo.trim();
        try (PreparedStatement ps = c.prepareStatement("UPDATE tb_inv_fisico_ubica SET F_Contador = ? WHERE F_IdInv = ? "
                + "AND F_Estatus = ?" + (p.isEmpty() ? "" : " AND F_ClaUbi LIKE ?"))) {
            ps.setString(1, quien);
            ps.setInt(2, id);
            ps.setString(3, ReglasInventario.PENDIENTE);
            if (!p.isEmpty()) {
                ps.setString(4, ReglasInventario.prefijoLike(p.toUpperCase()));
            }
            return ps.executeUpdate();
        }
    }

    public static void cancelar(Connection c, int id, String usuario, String motivo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE tb_inv_fisico SET F_Estatus = ?, F_UsuCierre = ?, F_FecCierre = NOW(), "
                + "F_Motivo = ? WHERE F_IdInv = ? AND F_Estatus = ?")) {
            ps.setString(1, ReglasInventario.CANCELADO);
            ps.setString(2, usuario);
            ps.setString(3, motivo.trim());
            ps.setInt(4, id);
            ps.setString(5, ReglasInventario.ABIERTO);
            if (ps.executeUpdate() != 1) {
                throw ErrorBase.rechazo("El inventario " + id + " no existe o ya no está abierto.");
            }
        }
    }

    /** Inventarios (todos o los de un estatus), del más reciente al más antiguo, con su avance. */
    public static List<Map<String, Object>> inventarios(Connection c, String estatus) throws SQLException {
        List<Map<String, Object>> r = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT i.F_IdInv, i.F_Tipo, i.F_Criterio, i.F_Filtro, IFNULL(p.F_DesProy, '') proy, i.F_Descripcion, "
                + "DATE_FORMAT(i.F_FecProg, '%d/%m/%Y') prog, i.F_Tolerancia, i.F_Estatus, i.F_UsuAlta, DATE_FORMAT(i.F_FecAlta, '%d/%m/%Y %H:%i') alta, "
                + "IFNULL(i.F_Documento, '') doc, "
                + "(SELECT COUNT(*) FROM tb_inv_fisico_ubica u WHERE u.F_IdInv = i.F_IdInv) ubis, "
                + "(SELECT COUNT(*) FROM tb_inv_fisico_ubica u WHERE u.F_IdInv = i.F_IdInv AND u.F_Estatus = 'CONTADA') contadas, "
                + "(SELECT COUNT(*) FROM tb_inv_fisico_ubica u WHERE u.F_IdInv = i.F_IdInv AND u.F_Estatus = 'PENDIENTE' AND u.F_Ronda = 2) segundo "
                + "FROM tb_inv_fisico i LEFT JOIN tb_proyectos p ON p.F_Id = i.F_Proyecto "
                + (estatus == null ? "" : "WHERE i.F_Estatus = ? ") + "ORDER BY i.F_IdInv DESC LIMIT 300",
                estatus == null ? new Object[0] : new Object[]{estatus})) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.entero(1));
            m.put("tipo", f.get(2));
            m.put("criterio", f.get(3));
            m.put("filtro", f.get(4));
            m.put("proyecto", f.get(5));
            m.put("descripcion", f.get(6));
            m.put("programado", f.get(7));
            m.put("tolerancia", f.entero(8));
            m.put("estatus", f.get(9));
            m.put("usuario", f.get(10));
            m.put("alta", f.get(11));
            m.put("documento", f.get(12));
            m.put("ubicaciones", f.entero(13));
            m.put("contadas", f.entero(14));
            m.put("segundoConteo", f.entero(15));
            r.add(m);
        }
        return r;
    }

    /** Usuarios activos de Almacén para asignar como contadores. */
    public static List<Map<String, Object>> usuarios(Connection c) throws SQLException {
        List<Map<String, Object>> r = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT F_Usu, TRIM(CONCAT(F_Nombre, ' ', F_Apellido)) FROM tb_usuarios "
                + "WHERE F_Status = 'A' AND F_Acceso = 'ALMACEN' ORDER BY F_Usu")) {
            r.add(Map.of("usuario", f.get(1), "nombre", f.get(2) == null ? "" : f.get(2)));
        }
        return r;
    }

    /* ================================================================== conteo (a ciegas) */

    /** Inventarios abiertos en los que el usuario tiene ubicaciones por contar. */
    public static List<Map<String, Object>> porContar(Connection c, String usuario) throws SQLException {
        List<Map<String, Object>> r = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT i.F_IdInv, i.F_Descripcion, i.F_Tipo, COUNT(*) FROM tb_inv_fisico i "
                + "JOIN tb_inv_fisico_ubica u ON u.F_IdInv = i.F_IdInv "
                + "WHERE i.F_Estatus = 'ABIERTO' AND u.F_Estatus = 'PENDIENTE' AND (u.F_Contador IS NULL OR u.F_Contador = ?) "
                + "AND (u.F_Ronda = 1 OR u.F_UsuConteo IS NULL OR u.F_UsuConteo <> ?) "
                + "GROUP BY i.F_IdInv, i.F_Descripcion, i.F_Tipo ORDER BY i.F_IdInv", usuario, usuario)) {
            r.add(Map.of("id", f.entero(1), "descripcion", f.get(2), "tipo", f.get(3), "pendientes", f.entero(4)));
        }
        return r;
    }

    /** Ubicaciones que le tocan al usuario en el inventario (sin existencias: el conteo es a ciegas). */
    public static List<Map<String, Object>> pendientes(Connection c, int id, String usuario) throws SQLException {
        List<Map<String, Object>> r = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT u.F_ClaUbi, IFNULL(b.F_DesUbi, u.F_ClaUbi), u.F_Ronda FROM tb_inv_fisico_ubica u "
                + "JOIN tb_inv_fisico i ON i.F_IdInv = u.F_IdInv LEFT JOIN tb_ubica b ON b.F_ClaUbi = u.F_ClaUbi "
                + "WHERE u.F_IdInv = ? AND i.F_Estatus = 'ABIERTO' AND u.F_Estatus = 'PENDIENTE' "
                + "AND (u.F_Contador IS NULL OR u.F_Contador = ?) AND (u.F_Ronda = 1 OR u.F_UsuConteo IS NULL OR u.F_UsuConteo <> ?) "
                + "ORDER BY u.F_Ronda DESC, u.F_ClaUbi", id, usuario, usuario)) {
            r.add(Map.of("ubicacion", f.get(1), "descripcion", f.get(2), "ronda", f.entero(3)));
        }
        return r;
    }

    /** Lotes que coinciden con lo escaneado (código de barras, lote, clave o folio), sin existencias. Máx. 50. */
    public static List<Map<String, Object>> buscarLote(Connection c, String texto) throws SQLException {
        String t = texto == null ? "" : texto.trim();
        List<Map<String, Object>> r = new ArrayList<>();
        if (t.isEmpty()) {
            return r;
        }
        Integer folio = t.matches("\\d{1,9}") ? Integer.valueOf(t) : -1;
        for (Fila f : Consultas.lista(c, "SELECT l.F_FolLot, l.F_ClaPro, MAX(m.F_DesPro), l.F_ClaLot, DATE_FORMAT(l.F_FecCad, '%d/%m/%Y'), "
                + "MAX(IFNULL(p.F_DesProy, '')) FROM tb_lote l JOIN tb_medica m ON m.F_ClaPro = l.F_ClaPro "
                + "LEFT JOIN tb_proyectos p ON p.F_Id = l.F_Proyecto "
                + "WHERE l.F_Cb = ? OR l.F_ClaLot = ? OR l.F_ClaPro = ? OR l.F_FolLot = ? "
                + "GROUP BY l.F_FolLot, l.F_ClaPro, l.F_ClaLot, l.F_FecCad ORDER BY l.F_ClaPro, l.F_FecCad, l.F_ClaLot LIMIT 50",
                t, t, t, folio)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("folio", f.entero(1));
            m.put("clave", f.get(2));
            m.put("descripcion", f.get(3));
            m.put("lote", f.get(4));
            m.put("caducidad", f.get(5));
            m.put("proyecto", f.get(6));
            r.add(m);
        }
        return r;
    }

    /** La ubicación escaneada, si le toca al usuario en este inventario. Error (texto) o la ubicación. */
    public static Map<String, Object> ubicacionPorContar(Connection c, int id, String texto, String usuario) throws SQLException {
        String u = mx.medalfa.sialss.inventario.RedistribucionVarios.resolverUbicacion(c, texto, new HashMap<>());
        if (u == null && texto != null && !texto.isBlank()) {
            // También por la descripción (lo que se lee en la etiqueta, p. ej. 2PS3-L3-F2), solo entre las del inventario.
            List<Fila> d = Consultas.lista(c, "SELECT b.F_ClaUbi FROM tb_ubica b JOIN tb_inv_fisico_ubica i ON i.F_ClaUbi = b.F_ClaUbi "
                    + "AND i.F_IdInv = ? WHERE b.F_DesUbi = ? LIMIT 2", id, texto.trim());
            if (d.size() == 1) {
                u = d.get(0).get(1);
            }
        }
        if (u == null) {
            return Map.of("error", "La ubicación \"" + texto + "\" no existe.");
        }
        List<Fila> f = Consultas.lista(c, "SELECT u.F_Estatus, u.F_Ronda, IFNULL(u.F_Contador, ''), IFNULL(u.F_UsuConteo, ''), "
                + "IFNULL(b.F_DesUbi, u.F_ClaUbi) FROM tb_inv_fisico_ubica u LEFT JOIN tb_ubica b ON b.F_ClaUbi = u.F_ClaUbi "
                + "WHERE u.F_IdInv = ? AND u.F_ClaUbi = ?", id, u);
        if (f.isEmpty()) {
            return Map.of("error", "La ubicación " + u + " no es de este inventario.");
        }
        Fila x = f.get(0);
        if (ReglasInventario.CONTADA.equals(x.get(1))) {
            return Map.of("error", "La ubicación " + u + " ya está contada.");
        }
        if (!x.get(3).isEmpty() && !x.get(3).equalsIgnoreCase(usuario)) {
            return Map.of("error", "La ubicación " + u + " está asignada a " + x.get(3) + ".");
        }
        if (x.entero(2) == 2) {
            String no = ReglasInventario.motivoSegundoContador(x.get(4), usuario);
            if (no != null) {
                return Map.of("error", no);
            }
        }
        return Map.of("ubicacion", u, "descripcion", x.get(5), "ronda", x.entero(2));
    }

    /**
     * Guarda el conteo completo de una ubicación. Ronda 1: lo no contado vale 0; si un renglón pasa la tolerancia, la
     * ubicación queda para segundo conteo (otra persona). Ronda 2: el conteo completo es el valor final.
     */
    public static String contar(Connection c, int id, String ubicacion, List<Conteo> conteos, String usuario) throws SQLException {
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            List<Fila> inv = Consultas.lista(c, "SELECT F_Estatus, F_Tolerancia FROM tb_inv_fisico WHERE F_IdInv = ? FOR UPDATE", id);
            if (inv.isEmpty() || !ReglasInventario.ABIERTO.equals(inv.get(0).get(1))) {
                throw ErrorBase.rechazo("El inventario " + id + " no existe o ya no está abierto.");
            }
            int tolerancia = inv.get(0).entero(2);
            List<Fila> ub = Consultas.lista(c, "SELECT F_Estatus, F_Ronda, IFNULL(F_Contador, ''), IFNULL(F_UsuConteo, '') "
                    + "FROM tb_inv_fisico_ubica WHERE F_IdInv = ? AND F_ClaUbi = ? FOR UPDATE", id, ubicacion);
            if (ub.isEmpty()) {
                throw ErrorBase.rechazo("La ubicación " + ubicacion + " no es de este inventario.");
            }
            Fila u = ub.get(0);
            if (!ReglasInventario.PENDIENTE.equals(u.get(1))) {
                throw ErrorBase.rechazo("La ubicación " + ubicacion + " ya está contada.");
            }
            if (!u.get(3).isEmpty() && !u.get(3).equalsIgnoreCase(usuario)) {
                throw ErrorBase.rechazo("La ubicación " + ubicacion + " está asignada a " + u.get(3) + ".");
            }
            int ronda = u.entero(2);
            if (ronda == 2) {
                String no = ReglasInventario.motivoSegundoContador(u.get(4), usuario);
                if (no != null) {
                    throw ErrorBase.rechazo(no);
                }
            }
            Map<Integer, Integer> porFolio = new LinkedHashMap<>();
            for (Conteo k : conteos) {
                String no = ReglasInventario.motivoCantidad(k.cantidad());
                if (no != null) {
                    throw ErrorBase.rechazo("Folio " + k.folio() + ": " + no + ".");
                }
                porFolio.merge(k.folio(), k.cantidad(), Integer::sum);
            }
            String col = ronda == 2 ? "2" : "1";
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_inv_fisico_lote SET F_Conteo" + col + " = 0, F_UsuConteo" + col
                    + " = ?, F_FecConteo" + col + " = NOW() WHERE F_IdInv = ? AND F_ClaUbi = ?")) {
                ps.setString(1, usuario);
                ps.setInt(2, id);
                ps.setString(3, ubicacion);
                ps.executeUpdate();
            }
            if (ronda == 1) {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM tb_inv_fisico_lote WHERE F_IdInv = ? AND F_ClaUbi = ? AND F_Encontrado = 1")) {
                    ps.setInt(1, id);
                    ps.setString(2, ubicacion);
                    ps.executeUpdate();
                }
            }
            int encontrados = 0;
            for (Map.Entry<Integer, Integer> e : porFolio.entrySet()) {
                List<Fila> renglon = Consultas.lista(c, "SELECT F_IdRen FROM tb_inv_fisico_lote WHERE F_IdInv = ? AND F_ClaUbi = ? "
                        + "AND F_FolLot = ? ORDER BY F_Encontrado, F_IdRen LIMIT 1", id, ubicacion, e.getKey());
                if (!renglon.isEmpty()) {
                    try (PreparedStatement ps = c.prepareStatement("UPDATE tb_inv_fisico_lote SET F_Conteo" + col + " = ? WHERE F_IdRen = ?")) {
                        ps.setInt(1, e.getValue());
                        ps.setInt(2, renglon.get(0).entero(1));
                        ps.executeUpdate();
                    }
                    continue;
                }
                List<Fila> lote = Consultas.lista(c, "SELECT F_ClaPro, F_ClaLot, F_FecCad, F_Proyecto, "
                        + "(SELECT x.F_IdLote FROM tb_lote x WHERE x.F_FolLot = l.F_FolLot AND x.F_Ubica = ? ORDER BY x.F_IdLote LIMIT 1) "
                        + "FROM tb_lote l WHERE l.F_FolLot = ? ORDER BY l.F_IdLote LIMIT 1", ubicacion, e.getKey());
                if (lote.isEmpty()) {
                    throw ErrorBase.rechazo("El folio de lote " + e.getKey() + " no existe.");
                }
                Fila l = lote.get(0);
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO tb_inv_fisico_lote (F_IdInv, F_ClaUbi, F_IdLote, F_ClaPro, F_ClaLot, "
                        + "F_FecCad, F_FolLot, F_Proyecto, F_ExiSistema, F_Encontrado, F_Conteo1, F_UsuConteo1, F_FecConteo1, F_Conteo2, "
                        + "F_UsuConteo2, F_FecConteo2) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, 1, ?, ?, NOW(), ?, ?, ?)")) {
                    ps.setInt(1, id);
                    ps.setString(2, ubicacion);
                    ps.setObject(3, l.get(5) == null ? null : Integer.valueOf(l.get(5)));
                    ps.setString(4, l.get(1));
                    ps.setString(5, l.get(2));
                    ps.setString(6, l.get(3));
                    ps.setInt(7, e.getKey());
                    ps.setInt(8, l.entero(4));
                    ps.setInt(9, ronda == 1 ? e.getValue() : 0);
                    ps.setString(10, ronda == 1 ? usuario : u.get(4));
                    if (ronda == 2) {
                        ps.setInt(11, e.getValue());
                        ps.setString(12, usuario);
                        ps.setObject(13, java.time.LocalDateTime.now());
                    } else {
                        ps.setObject(11, null);
                        ps.setObject(12, null);
                        ps.setObject(13, null);
                    }
                    ps.executeUpdate();
                }
                encontrados++;
            }
            int fuera = 0;
            if (ronda == 1) {
                for (Fila f : Consultas.lista(c, "SELECT F_ExiSistema, F_Conteo1 FROM tb_inv_fisico_lote WHERE F_IdInv = ? AND F_ClaUbi = ?", id, ubicacion)) {
                    if (ReglasInventario.pideSegundoConteo(f.entero(1), f.entero(2), tolerancia)) {
                        fuera++;
                    }
                }
            }
            String estatus = fuera > 0 ? ReglasInventario.PENDIENTE : ReglasInventario.CONTADA;
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_inv_fisico_ubica SET F_Estatus = ?, F_Ronda = ?"
                    + (ronda == 1 ? ", F_UsuConteo = ?, F_FecConteo = NOW()" : "") + " WHERE F_IdInv = ? AND F_ClaUbi = ?")) {
                int i = 1;
                ps.setString(i++, estatus);
                ps.setInt(i++, fuera > 0 ? 2 : ronda);
                if (ronda == 1) {
                    ps.setString(i++, usuario);
                }
                ps.setInt(i++, id);
                ps.setString(i, ubicacion);
                ps.executeUpdate();
            }
            c.commit();
            int piezas = porFolio.values().stream().mapToInt(Integer::intValue).sum();
            String base = "Ubicación " + ubicacion + ": " + porFolio.size() + (porFolio.size() == 1 ? " lote" : " lotes") + ", "
                    + piezas + (piezas == 1 ? " pieza" : " piezas") + (encontrados > 0 ? " (" + encontrados + " sin registro en esa ubicación)" : "") + ". ";
            if (fuera > 0) {
                return base + "Hay diferencias fuera de la tolerancia: la ubicación pasa a segundo conteo, que debe hacer otra persona.";
            }
            return base + (ronda == 2 ? "Segundo conteo guardado." : "Conteo guardado.");
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
    }

    /* ================================================================== revisión y ajuste */

    private static final String RENGLONES = "SELECT r.F_IdRen, r.F_ClaUbi, IFNULL(b.F_DesUbi, r.F_ClaUbi) desUbi, r.F_IdLote, r.F_ClaPro, "
            + "IFNULL(m.F_DesPro, '') desPro, r.F_ClaLot, DATE_FORMAT(r.F_FecCad, '%d/%m/%Y') cad, r.F_FolLot, IFNULL(p.F_DesProy, '') desProy, "
            + "r.F_ExiSistema, r.F_Encontrado, r.F_Conteo1, IFNULL(r.F_UsuConteo1, '') usu1, r.F_Conteo2, IFNULL(r.F_UsuConteo2, '') usu2, "
            + "r.F_Ajuste, IFNULL(CAST(NULLIF(TRIM(m.F_Costo), '') AS DECIMAL(14,4)), 0) costo, "
            + "CASE WHEN r.F_IdLote IS NOT NULL THEN IFNULL((SELECT l.F_ExiLot FROM tb_lote l WHERE l.F_IdLote = r.F_IdLote), 0) "
            + "ELSE IFNULL((SELECT SUM(l.F_ExiLot) FROM tb_lote l WHERE l.F_FolLot = r.F_FolLot AND l.F_Ubica = r.F_ClaUbi), 0) END actual, "
            + "u.F_Estatus estUbi, u.F_Ronda "
            + "FROM tb_inv_fisico_lote r JOIN tb_inv_fisico_ubica u ON u.F_IdInv = r.F_IdInv AND u.F_ClaUbi = r.F_ClaUbi "
            + "LEFT JOIN tb_medica m ON m.F_ClaPro = r.F_ClaPro LEFT JOIN tb_ubica b ON b.F_ClaUbi = r.F_ClaUbi "
            + "LEFT JOIN tb_proyectos p ON p.F_Id = r.F_Proyecto WHERE r.F_IdInv = ? ORDER BY r.F_ClaUbi, r.F_ClaPro, r.F_FecCad, r.F_ClaLot";

    /**
     * Todo el inventario para la revisión: datos, ubicaciones (con lotes que llegaron después de congelar), renglones
     * con sistema, conteos, final, diferencia e importe, y si ya se puede ajustar.
     */
    public static Map<String, Object> detalle(Connection c, int id) throws SQLException {
        List<Map<String, Object>> invs = inventarios(c, null).stream().filter(m -> ((Integer) m.get("id")) == id).toList();
        if (invs.isEmpty()) {
            List<Fila> f = Consultas.lista(c, "SELECT 1 FROM tb_inv_fisico WHERE F_IdInv = ?", id);
            if (f.isEmpty()) {
                return null;
            }
        }
        Map<String, Object> inv = invs.isEmpty() ? new LinkedHashMap<>() : new LinkedHashMap<>(invs.get(0));
        if (invs.isEmpty()) {
            inv.putAll(uno(c, id));
        }
        boolean abierto = ReglasInventario.ABIERTO.equals(inv.get("estatus"));
        Map<String, Integer> nuevos = new HashMap<>();
        if (abierto) {
            for (Fila f : Consultas.lista(c, "SELECT l.F_Ubica, COUNT(*) FROM tb_lote l JOIN tb_inv_fisico_ubica u "
                    + "ON u.F_ClaUbi = l.F_Ubica AND u.F_IdInv = ? WHERE l.F_ExiLot > 0 AND NOT EXISTS (SELECT 1 FROM tb_inv_fisico_lote r "
                    + "WHERE r.F_IdInv = u.F_IdInv AND r.F_ClaUbi = l.F_Ubica AND (r.F_IdLote = l.F_IdLote OR (r.F_IdLote IS NULL AND r.F_FolLot = l.F_FolLot))) "
                    + "GROUP BY l.F_Ubica", id)) {
                nuevos.put(f.get(1), f.entero(2));
            }
        }
        List<Map<String, Object>> renglones = new ArrayList<>();
        Map<String, Integer> movidosPorUbi = new HashMap<>();
        int conDiferencia = 0;
        int contados = 0;
        long sobrante = 0;
        long faltante = 0;
        double importeSobrante = 0;
        double importeFaltante = 0;
        for (Fila f : Consultas.lista(c, RENGLONES, id)) {
            Integer c1 = f.get("F_Conteo1") == null ? null : f.entero("F_Conteo1");
            Integer c2 = f.get("F_Conteo2") == null ? null : f.entero("F_Conteo2");
            boolean contada = ReglasInventario.CONTADA.equals(f.get("estUbi"));
            Integer fin = contada ? ReglasInventario.valorFinal(c1, c2) : null;
            int sistema = f.entero("F_ExiSistema");
            int actual = f.entero("actual");
            boolean movido = abierto && actual != sistema;
            if (movido) {
                movidosPorUbi.merge(f.get("F_ClaUbi"), 1, Integer::sum);
            }
            double costo = Double.parseDouble(f.get("costo"));
            Integer dif = fin == null ? null : fin - sistema;
            if (fin != null) {
                contados++;
                if (dif != 0) {
                    conDiferencia++;
                }
                if (dif > 0) {
                    sobrante += dif;
                    importeSobrante += dif * costo;
                } else if (dif < 0) {
                    faltante -= dif;
                    importeFaltante -= dif * costo;
                }
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("renglon", f.entero("F_IdRen"));
            m.put("ubicacion", f.get("F_ClaUbi"));
            m.put("desUbicacion", f.get("desUbi"));
            m.put("clave", f.get("F_ClaPro"));
            m.put("descripcion", f.get("desPro"));
            m.put("lote", f.get("F_ClaLot"));
            m.put("caducidad", f.get("cad"));
            m.put("folio", f.entero("F_FolLot"));
            m.put("proyecto", f.get("desProy"));
            m.put("sistema", sistema);
            m.put("encontrado", "1".equals(f.get("F_Encontrado")));
            m.put("conteo1", c1);
            m.put("contador1", f.get("usu1"));
            m.put("conteo2", c2);
            m.put("contador2", f.get("usu2"));
            m.put("final", fin);
            m.put("diferencia", dif);
            m.put("importe", dif == null ? 0 : Math.round(dif * costo * 100) / 100.0);
            m.put("ajuste", f.get("F_Ajuste") == null ? null : f.entero("F_Ajuste"));
            m.put("actual", abierto ? actual : null);
            m.put("movido", movido);
            m.put("estatusUbicacion", f.get("estUbi"));
            renglones.add(m);
        }
        List<Map<String, Object>> ubicaciones = new ArrayList<>();
        int contadas = 0;
        int segundo = 0;
        int movidas = 0;
        for (Fila f : Consultas.lista(c, "SELECT u.F_ClaUbi, IFNULL(b.F_DesUbi, u.F_ClaUbi), u.F_Estatus, u.F_Ronda, IFNULL(u.F_Contador, ''), "
                + "IFNULL(u.F_UsuConteo, ''), IFNULL(DATE_FORMAT(u.F_FecConteo, '%d/%m/%Y %H:%i'), ''), "
                + "(SELECT COUNT(*) FROM tb_inv_fisico_lote r WHERE r.F_IdInv = u.F_IdInv AND r.F_ClaUbi = u.F_ClaUbi) "
                + "FROM tb_inv_fisico_ubica u LEFT JOIN tb_ubica b ON b.F_ClaUbi = u.F_ClaUbi WHERE u.F_IdInv = ? ORDER BY u.F_ClaUbi", id)) {
            String clave = f.get(1);
            int n = nuevos.getOrDefault(clave, 0);
            int mov = movidosPorUbi.getOrDefault(clave, 0);
            boolean movida = n > 0 || mov > 0;
            if (ReglasInventario.CONTADA.equals(f.get(3))) {
                contadas++;
            } else if (f.entero(4) == 2) {
                segundo++;
            }
            if (movida) {
                movidas++;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ubicacion", clave);
            m.put("descripcion", f.get(2));
            m.put("estatus", f.get(3));
            m.put("ronda", f.entero(4));
            m.put("contador", f.get(5));
            m.put("primerConteo", f.get(6));
            m.put("fecha", f.get(7));
            m.put("lotes", f.entero(8));
            m.put("lotesNuevos", n);
            m.put("lotesMovidos", mov);
            m.put("movida", movida);
            ubicaciones.add(m);
        }
        String porque = null;
        if (!abierto) {
            porque = "El inventario está " + String.valueOf(inv.get("estatus")).toLowerCase() + ".";
        } else if (contadas < ubicaciones.size()) {
            int faltan = ubicaciones.size() - contadas;
            porque = (faltan == 1 ? "Falta 1 ubicación" : "Faltan " + faltan + " ubicaciones") + " por contar" + (segundo > 0 ? " (" + segundo + " en segundo conteo)" : "") + ".";
        } else if (movidas > 0) {
            porque = movidas + (movidas == 1 ? " ubicación tuvo" : " ubicaciones tuvieron")
                    + " movimientos después de congelar la existencia: pida el reconteo antes de ajustar.";
        }
        Map<String, Object> resumen = new LinkedHashMap<>();
        resumen.put("ubicaciones", ubicaciones.size());
        resumen.put("contadas", contadas);
        resumen.put("segundoConteo", segundo);
        resumen.put("movidas", movidas);
        resumen.put("renglones", renglones.size());
        resumen.put("contados", contados);
        resumen.put("conDiferencia", conDiferencia);
        resumen.put("exactitud", ReglasInventario.exactitud(contados, contados - conDiferencia));
        resumen.put("sobrante", sobrante);
        resumen.put("faltante", faltante);
        resumen.put("importeSobrante", Math.round(importeSobrante * 100) / 100.0);
        resumen.put("importeFaltante", Math.round(importeFaltante * 100) / 100.0);
        resumen.put("puedeAjustar", porque == null);
        resumen.put("porQueNo", porque == null ? "" : porque);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("inventario", inv);
        r.put("resumen", resumen);
        r.put("ubicaciones", ubicaciones);
        r.put("renglones", renglones);
        return r;
    }

    private static Map<String, Object> uno(Connection c, int id) throws SQLException {
        Fila f = Consultas.lista(c, "SELECT F_IdInv, F_Estatus, F_Descripcion FROM tb_inv_fisico WHERE F_IdInv = ?", id).get(0);
        return Map.of("id", f.entero(1), "estatus", f.get(2), "descripcion", f.get(3));
    }

    /** Vuelve a congelar la existencia de las ubicaciones y las deja pendientes de primer conteo. */
    public static int reconteo(Connection c, int id, List<String> ubicaciones) throws SQLException {
        if (ubicaciones.isEmpty()) {
            throw ErrorBase.rechazo("Elija las ubicaciones que se van a volver a contar.");
        }
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            abierto(c, id, true);
            int n = 0;
            for (String u : ubicaciones) {
                List<Fila> f = Consultas.lista(c, "SELECT 1 FROM tb_inv_fisico_ubica WHERE F_IdInv = ? AND F_ClaUbi = ? FOR UPDATE", id, u);
                if (f.isEmpty()) {
                    throw ErrorBase.rechazo("La ubicación " + u + " no es de este inventario.");
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM tb_inv_fisico_lote WHERE F_IdInv = ? AND F_ClaUbi = ?")) {
                    ps.setInt(1, id);
                    ps.setString(2, u);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE tb_inv_fisico_ubica SET F_Estatus = 'PENDIENTE', F_Ronda = 1, "
                        + "F_UsuConteo = NULL, F_FecConteo = NULL WHERE F_IdInv = ? AND F_ClaUbi = ?")) {
                    ps.setInt(1, id);
                    ps.setString(2, u);
                    ps.executeUpdate();
                }
                congelar(c, id, List.of(u));
                n++;
            }
            c.commit();
            return n;
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
    }

    private static void abierto(Connection c, int id, boolean bloquear) throws SQLException {
        List<Fila> f = Consultas.lista(c, "SELECT F_Estatus FROM tb_inv_fisico WHERE F_IdInv = ?" + (bloquear ? " FOR UPDATE" : ""), id);
        if (f.isEmpty() || !ReglasInventario.ABIERTO.equals(f.get(0).get(1))) {
            throw ErrorBase.rechazo("El inventario " + id + " no existe o ya no está abierto.");
        }
    }

    /**
     * Aplica los ajustes y cierra el inventario. Vuelve a revisar con los lotes bloqueados: todas las ubicaciones
     * contadas y sin movimientos desde que se congeló la existencia.
     */
    public static String ajustar(Connection c, int id, String usuario, String motivo) throws SQLException {
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            abierto(c, id, true);
            List<String> ubis = new ArrayList<>();
            for (Fila f : Consultas.lista(c, "SELECT F_ClaUbi FROM tb_inv_fisico_ubica WHERE F_IdInv = ?", id)) {
                ubis.add(f.get(1));
            }
            for (List<String> b : bloques(ubis)) {
                Consultas.lista(c, "SELECT F_IdLote FROM tb_lote WHERE F_Ubica IN (" + Consultas.marcas(b.size()) + ") FOR UPDATE", b);
            }
            Map<String, Object> d = detalle(c, id);
            @SuppressWarnings("unchecked")
            Map<String, Object> resumen = (Map<String, Object>) d.get("resumen");
            if (!Boolean.TRUE.equals(resumen.get("puedeAjustar"))) {
                throw ErrorBase.rechazo("No se aplicó ningún ajuste. " + resumen.get("porQueNo"));
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> renglones = (List<Map<String, Object>>) d.get("renglones");
            String comentario = ("Inventario " + id + ": " + motivo.trim());
            if (comentario.length() > 100) {
                comentario = comentario.substring(0, 100);
            }
            Integer documento = null;
            int entradas = 0;
            int salidas = 0;
            long piezasEntrada = 0;
            long piezasSalida = 0;
            try (PreparedStatement kardex = c.prepareStatement("INSERT INTO tb_movinv (F_FecMov, F_DocMov, F_ConMov, F_ProMov, F_CantMov, "
                    + "F_CostMov, F_TotMov, F_SigMov, F_LotMov, F_UbiMov, F_ClaProve, F_hora, F_User, F_Comentarios) "
                    + "SELECT CURDATE(), ?, ?, l.F_ClaPro, ?, IFNULL(CAST(NULLIF(TRIM(m.F_Costo), '') AS DECIMAL(14,2)), 0), "
                    + "IFNULL(CAST(NULLIF(TRIM(m.F_Costo), '') AS DECIMAL(14,2)), 0) * ?, ?, l.F_FolLot, l.F_Ubica, IFNULL(l.F_ClaOrg, 0), "
                    + "CURTIME(), ?, ? FROM tb_lote l LEFT JOIN tb_medica m ON m.F_ClaPro = l.F_ClaPro WHERE l.F_IdLote = ?");
                 PreparedStatement salida = c.prepareStatement("UPDATE tb_lote SET F_ExiLot = F_ExiLot - ? WHERE F_IdLote = ? AND F_ExiLot >= ?");
                 PreparedStatement entrada = c.prepareStatement("UPDATE tb_lote SET F_ExiLot = F_ExiLot + ? WHERE F_IdLote = ?");
                 PreparedStatement nuevo = c.prepareStatement("INSERT INTO tb_lote (F_ClaPro, F_ClaLot, F_FecCad, F_ExiLot, F_FolLot, "
                         + "F_ClaOrg, F_Ubica, F_FecFab, F_Cb, F_ClaMar, F_Origen, F_ClaPrv, F_tarima, F_Proyecto, F_Modelo, F_IdEstatus) "
                         + "SELECT F_ClaPro, F_ClaLot, F_FecCad, 0, F_FolLot, F_ClaOrg, ?, F_FecFab, F_Cb, F_ClaMar, F_Origen, F_ClaPrv, "
                         + "F_tarima, F_Proyecto, F_Modelo, F_IdEstatus FROM tb_lote WHERE F_FolLot = ? ORDER BY F_IdLote LIMIT 1",
                         Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement guardar = c.prepareStatement("UPDATE tb_inv_fisico_lote SET F_Ajuste = ?, F_IdLote = IFNULL(F_IdLote, ?) WHERE F_IdRen = ?")) {
                for (Map<String, Object> r : renglones) {
                    int dif = (Integer) r.get("diferencia");
                    int renglon = (Integer) r.get("renglon");
                    Integer idLote = idLote(c, renglon);
                    if (dif != 0 && documento == null) {
                        documento = Folios.siguienteDocumento(c);
                    }
                    if (dif < 0) {
                        salida.setInt(1, -dif);
                        salida.setObject(2, idLote);
                        salida.setInt(3, -dif);
                        if (idLote == null || salida.executeUpdate() != 1) {
                            throw ErrorBase.rechazo("No se aplicó ningún ajuste: el lote " + r.get("lote") + " en " + r.get("ubicacion")
                                    + " ya no tiene las piezas. Pida el reconteo de la ubicación.");
                        }
                        movimiento(kardex, documento, ReglasInventario.CONCEPTO_SALIDA, -dif, -1, idLote, usuario, comentario);
                        salidas++;
                        piezasSalida -= dif;
                    } else if (dif > 0) {
                        if (idLote == null) {
                            List<Fila> ya = Consultas.lista(c, "SELECT F_IdLote FROM tb_lote WHERE F_FolLot = ? AND F_Ubica = ? ORDER BY F_IdLote LIMIT 1",
                                    r.get("folio"), r.get("ubicacion"));
                            if (!ya.isEmpty()) {
                                idLote = ya.get(0).entero(1);
                            } else {
                                nuevo.setString(1, (String) r.get("ubicacion"));
                                nuevo.setInt(2, (Integer) r.get("folio"));
                                if (nuevo.executeUpdate() != 1) {
                                    throw ErrorBase.rechazo("No se aplicó ningún ajuste: el folio " + r.get("folio") + " ya no existe.");
                                }
                                try (ResultSet rs = nuevo.getGeneratedKeys()) {
                                    rs.next();
                                    idLote = rs.getInt(1);
                                }
                            }
                        }
                        entrada.setInt(1, dif);
                        entrada.setInt(2, idLote);
                        entrada.executeUpdate();
                        movimiento(kardex, documento, ReglasInventario.CONCEPTO_ENTRADA, dif, 1, idLote, usuario, comentario);
                        entradas++;
                        piezasEntrada += dif;
                    }
                    guardar.setInt(1, dif);
                    guardar.setObject(2, idLote);
                    guardar.setInt(3, renglon);
                    guardar.executeUpdate();
                }
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_inv_fisico SET F_Estatus = ?, F_UsuCierre = ?, F_FecCierre = NOW(), "
                    + "F_Documento = ?, F_Motivo = ? WHERE F_IdInv = ?")) {
                ps.setString(1, ReglasInventario.AJUSTADO);
                ps.setString(2, usuario);
                ps.setObject(3, documento);
                ps.setString(4, motivo.trim());
                ps.setInt(5, id);
                ps.executeUpdate();
            }
            c.commit();
            int sinDif = renglones.size() - entradas - salidas;
            if (documento == null) {
                return "Inventario " + id + " cerrado sin diferencias: " + renglones.size() + " renglones coinciden con el sistema. No se generó ajuste.";
            }
            return "Inventario " + id + " ajustado con el documento " + documento + ": " + entradas
                    + (entradas == 1 ? " entrada" : " entradas") + " (+" + piezasEntrada + " piezas, concepto 13) y " + salidas
                    + (salidas == 1 ? " salida" : " salidas") + " (-" + piezasSalida + " piezas, concepto 68); " + sinDif
                    + " renglones sin diferencia.";
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
    }

    private static Integer idLote(Connection c, int renglon) throws SQLException {
        List<Fila> f = Consultas.lista(c, "SELECT F_IdLote FROM tb_inv_fisico_lote WHERE F_IdRen = ?", renglon);
        return f.isEmpty() || f.get(0).get(1) == null ? null : f.get(0).entero(1);
    }

    private static void movimiento(PreparedStatement ps, int documento, int concepto, int cantidad, int signo, int idLote,
                                   String usuario, String comentario) throws SQLException {
        ps.setString(1, String.valueOf(documento));
        ps.setInt(2, concepto);
        ps.setInt(3, cantidad);
        ps.setInt(4, cantidad);
        ps.setInt(5, signo);
        ps.setString(6, usuario);
        ps.setString(7, comentario);
        ps.setInt(8, idLote);
        if (ps.executeUpdate() != 1) {
            throw ErrorBase.rechazo("No se pudo registrar el kardex del lote " + idLote + ".");
        }
    }

    /* ================================================================== exactitud */

    /** Exactitud por inventario (ajustados y abiertos con conteos) y por contador, entre dos fechas de alta. */
    public static Map<String, Object> exactitud(Connection c, LocalDate desde, LocalDate hasta) throws SQLException {
        String fin = "IFNULL(r.F_Conteo2, r.F_Conteo1)";
        String costo = "IFNULL(CAST(NULLIF(TRIM(m.F_Costo), '') AS DECIMAL(14,4)), 0)";
        List<Map<String, Object>> porInventario = new ArrayList<>();
        int totRen = 0;
        int totSin = 0;
        for (Fila f : Consultas.lista(c, "SELECT i.F_IdInv, i.F_Tipo, i.F_Descripcion, DATE_FORMAT(i.F_FecAlta, '%d/%m/%Y'), i.F_Estatus, "
                + "IFNULL(i.F_Documento, ''), COUNT(r.F_IdRen), SUM(" + fin + " IS NOT NULL AND u.F_Estatus = 'CONTADA'), "
                + "SUM(u.F_Estatus = 'CONTADA' AND " + fin + " = r.F_ExiSistema), SUM(r.F_ExiSistema), "
                + "SUM(CASE WHEN u.F_Estatus = 'CONTADA' THEN " + fin + " ELSE 0 END), "
                + "SUM(CASE WHEN u.F_Estatus = 'CONTADA' THEN GREATEST(" + fin + " - r.F_ExiSistema, 0) ELSE 0 END), "
                + "SUM(CASE WHEN u.F_Estatus = 'CONTADA' THEN GREATEST(r.F_ExiSistema - " + fin + ", 0) ELSE 0 END), "
                + "SUM(CASE WHEN u.F_Estatus = 'CONTADA' THEN GREATEST(" + fin + " - r.F_ExiSistema, 0) * " + costo + " ELSE 0 END), "
                + "SUM(CASE WHEN u.F_Estatus = 'CONTADA' THEN GREATEST(r.F_ExiSistema - " + fin + ", 0) * " + costo + " ELSE 0 END) "
                + "FROM tb_inv_fisico i JOIN tb_inv_fisico_lote r ON r.F_IdInv = i.F_IdInv "
                + "JOIN tb_inv_fisico_ubica u ON u.F_IdInv = r.F_IdInv AND u.F_ClaUbi = r.F_ClaUbi "
                + "LEFT JOIN tb_medica m ON m.F_ClaPro = r.F_ClaPro "
                + "WHERE i.F_Estatus <> 'CANCELADO' AND DATE(i.F_FecAlta) BETWEEN ? AND ? "
                + "GROUP BY i.F_IdInv, i.F_Tipo, i.F_Descripcion, i.F_FecAlta, i.F_Estatus, i.F_Documento ORDER BY i.F_IdInv DESC",
                desde, hasta)) {
            int contados = f.entero(8);
            int sin = f.entero(9);
            totRen += contados;
            totSin += sin;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.entero(1));
            m.put("tipo", f.get(2));
            m.put("descripcion", f.get(3));
            m.put("alta", f.get(4));
            m.put("estatus", f.get(5));
            m.put("documento", f.get(6));
            m.put("renglones", f.entero(7));
            m.put("contados", contados);
            m.put("sinDiferencia", sin);
            m.put("exactitud", ReglasInventario.exactitud(contados, sin));
            m.put("sistema", f.entero(10));
            m.put("contado", f.entero(11));
            m.put("sobrante", f.entero(12));
            m.put("faltante", f.entero(13));
            m.put("importeSobrante", redondo(f.get(14)));
            m.put("importeFaltante", redondo(f.get(15)));
            porInventario.add(m);
        }
        List<Map<String, Object>> porContador = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT r.F_UsuConteo1, COUNT(*), SUM(r.F_Conteo1 = " + fin + "), COUNT(DISTINCT r.F_IdInv) "
                + "FROM tb_inv_fisico i JOIN tb_inv_fisico_lote r ON r.F_IdInv = i.F_IdInv "
                + "JOIN tb_inv_fisico_ubica u ON u.F_IdInv = r.F_IdInv AND u.F_ClaUbi = r.F_ClaUbi "
                + "WHERE i.F_Estatus <> 'CANCELADO' AND u.F_Estatus = 'CONTADA' AND r.F_UsuConteo1 IS NOT NULL "
                + "AND DATE(i.F_FecAlta) BETWEEN ? AND ? GROUP BY r.F_UsuConteo1 ORDER BY r.F_UsuConteo1", desde, hasta)) {
            int n = f.entero(2);
            int bien = f.entero(3);
            porContador.add(Map.of("contador", f.get(1), "renglones", n, "acertados", bien,
                    "exactitud", ReglasInventario.exactitud(n, bien), "inventarios", f.entero(4)));
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("inventarios", porInventario);
        r.put("contadores", porContador);
        r.put("exactitud", ReglasInventario.exactitud(totRen, totSin));
        r.put("renglones", totRen);
        return r;
    }

    private static double redondo(String v) {
        return v == null ? 0 : Math.round(Double.parseDouble(v) * 100) / 100.0;
    }

    /* ================================================================== utilidades */

    static <T> List<List<T>> bloques(List<T> l) {
        List<List<T>> r = new ArrayList<>();
        for (int i = 0; i < l.size(); i += BLOQUE) {
            r.add(l.subList(i, Math.min(l.size(), i + BLOQUE)));
        }
        return r;
    }

    static String fecha(LocalDate d) {
        return String.format("%02d/%02d/%04d", d.getDayOfMonth(), d.getMonthValue(), d.getYear());
    }
}
