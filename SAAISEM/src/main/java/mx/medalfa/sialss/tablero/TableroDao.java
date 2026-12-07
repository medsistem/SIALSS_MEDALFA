/*
 * Document   : TableroDao
 * Created on : 24/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.tablero;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Indicadores de los tableros de entradas y salidas del almacén, desde tb_movinv.
 * Entradas: F_SigMov = 1; salidas: F_SigMov = -1. La redistribución (1000 y 1001) se excluye: es un cambio de
 * ubicación dentro del almacén que se registra como salida y entrada a la vez.
 */
public final class TableroDao {

    /** Entradas o salidas: signo del movimiento y página de su tablero (para el permiso por menú). */
    public enum Tipo {
        ENTRADAS(1, "DashboardEntradas.jsp"),
        SALIDAS(-1, "DashboardSalidas.jsp");

        public final int signo;
        public final String pagina;

        Tipo(int signo, String pagina) {
            this.signo = signo;
            this.pagina = pagina;
        }

        public static Tipo de(String v) {
            return "salidas".equalsIgnoreCase(v) ? SALIDAS : "entradas".equalsIgnoreCase(v) ? ENTRADAS : null;
        }
    }

    /** Conceptos de movimientos internos que no son entrada ni salida del almacén. */
    static final String SIN_INTERNOS = "m.F_ConMov NOT IN (1000, 1001)";
    static final int TOP = 10;
    static final int RECIENTES = 100;

    private final Connection c;

    public TableroDao(Connection c) {
        this.c = c;
    }

    /** Filtro común; el proyecto sale del lote (tb_lote.F_Proyecto). */
    private record Filtro(String sql, List<Object> parametros) {
    }

    static String desde(Integer proyecto) {
        return " FROM tb_movinv m LEFT JOIN tb_lote l ON l.F_IdLote = m.F_LotMov"
                + " WHERE m.F_SigMov = ? AND " + SIN_INTERNOS + " AND m.F_FecMov BETWEEN ? AND ?"
                + (proyecto != null ? " AND l.F_Proyecto = ?" : "");
    }

    private static Filtro filtro(Tipo t, Rango r, Integer proyecto) {
        List<Object> p = new ArrayList<>(List.of(t.signo, java.sql.Date.valueOf(r.desde()), java.sql.Date.valueOf(r.hasta())));
        if (proyecto != null) {
            p.add(proyecto);
        }
        return new Filtro(desde(proyecto), p);
    }

    public Map<String, Object> datos(Tipo t, Rango r, Integer proyecto) throws SQLException {
        Filtro f = filtro(t, r, proyecto);
        Object[] p = f.parametros().toArray();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tipo", t.name().toLowerCase());
        m.put("desde", r.desde().toString());
        m.put("hasta", r.hasta().toString());
        m.put("porMes", r.porMes());
        m.put("resumen", resumen(f.sql(), p));
        Rango ant = r.anterior();
        Filtro fa = filtro(t, ant, proyecto);
        Map<String, Object> anterior = resumen(fa.sql(), fa.parametros().toArray());
        anterior.put("desde", ant.desde().toString());
        anterior.put("hasta", ant.hasta().toString());
        m.put("anterior", anterior);

        String periodo = r.porMes() ? "DATE_FORMAT(m.F_FecMov, '%Y-%m')" : "DATE_FORMAT(m.F_FecMov, '%Y-%m-%d')";
        m.put("serie", filas("SELECT " + periodo + " AS periodo, COUNT(*) AS movimientos, COALESCE(SUM(m.F_CantMov), 0) AS piezas,"
                + " COALESCE(SUM(m.F_TotMov), 0) AS importe" + f.sql() + " GROUP BY periodo ORDER BY periodo", p));
        m.put("conceptos", filas("SELECT m.F_ConMov AS id, COALESCE(c.F_DesCon, CONCAT('Concepto ', m.F_ConMov)) AS nombre,"
                + " COUNT(*) AS movimientos, COALESCE(SUM(m.F_CantMov), 0) AS piezas, COALESCE(SUM(m.F_TotMov), 0) AS importe"
                + f.sql().replace(" WHERE ", " LEFT JOIN tb_coninv c ON c.F_IdCon = m.F_ConMov WHERE ")
                + " GROUP BY m.F_ConMov, nombre ORDER BY piezas DESC", p));
        m.put("claves", filas("SELECT m.F_ProMov AS id, COALESCE(LEFT(md.F_DesPro, 120), '') AS nombre, COUNT(*) AS movimientos,"
                + " COALESCE(SUM(m.F_CantMov), 0) AS piezas, COALESCE(SUM(m.F_TotMov), 0) AS importe"
                + f.sql().replace(" WHERE ", " LEFT JOIN tb_medica md ON md.F_ClaPro = m.F_ProMov WHERE ")
                + " GROUP BY m.F_ProMov, nombre ORDER BY piezas DESC LIMIT " + TOP, p));
        m.put("proyectos", filas("SELECT COALESCE(l.F_Proyecto, 0) AS id, COALESCE(pr.F_DesProy, 'Sin proyecto') AS nombre,"
                + " COUNT(*) AS movimientos, COALESCE(SUM(m.F_CantMov), 0) AS piezas, COALESCE(SUM(m.F_TotMov), 0) AS importe"
                + f.sql().replace(" WHERE ", " LEFT JOIN tb_proyectos pr ON pr.F_Id = l.F_Proyecto WHERE ")
                + " GROUP BY id, nombre ORDER BY piezas DESC LIMIT " + TOP, p));
        if (t == Tipo.ENTRADAS) {
            m.put("proveedores", filas("SELECT m.F_ClaProve AS id, COALESCE(pv.F_NomPro, CONCAT('Proveedor ', m.F_ClaProve)) AS nombre,"
                    + " COUNT(*) AS movimientos, COALESCE(SUM(m.F_CantMov), 0) AS piezas, COALESCE(SUM(m.F_TotMov), 0) AS importe"
                    + f.sql().replace(" WHERE ", " LEFT JOIN tb_proveedor pv ON pv.F_ClaProve = m.F_ClaProve WHERE ")
                    + " GROUP BY m.F_ClaProve, nombre ORDER BY piezas DESC LIMIT " + TOP, p));
        }
        m.put("usuarios", filas("SELECT m.F_User AS id, m.F_User AS nombre, COUNT(*) AS movimientos,"
                + " COALESCE(SUM(m.F_CantMov), 0) AS piezas, COALESCE(SUM(m.F_TotMov), 0) AS importe"
                + f.sql() + " GROUP BY m.F_User ORDER BY movimientos DESC LIMIT " + TOP, p));
        m.put("recientes", filas("SELECT m.F_FecMov AS fecha, TIME_FORMAT(m.F_hora, '%H:%i') AS hora, m.F_ConMov AS concepto,"
                + " COALESCE(c.F_DesCon, '') AS nombreConcepto, m.F_ProMov AS clave, COALESCE(LEFT(md.F_DesPro, 80), '') AS descripcion,"
                + " COALESCE(l.F_ClaLot, '') AS lote, m.F_CantMov AS piezas, m.F_TotMov AS importe, COALESCE(m.F_DocMov, '') AS documento,"
                + " m.F_UbiMov AS ubicacion, m.F_User AS usuario"
                + f.sql().replace(" WHERE ", " LEFT JOIN tb_coninv c ON c.F_IdCon = m.F_ConMov"
                        + " LEFT JOIN tb_medica md ON md.F_ClaPro = m.F_ProMov WHERE ")
                + " ORDER BY m.F_FecMov DESC, m.F_IdMov DESC LIMIT " + RECIENTES, p));
        return m;
    }

    private Map<String, Object> resumen(String sql, Object[] p) throws SQLException {
        Fila f = Consultas.lista(c, "SELECT COUNT(*) AS movimientos, COALESCE(SUM(m.F_CantMov), 0) AS piezas,"
                + " COALESCE(SUM(m.F_TotMov), 0) AS importe, COUNT(DISTINCT m.F_ProMov) AS claves,"
                + " COUNT(DISTINCT NULLIF(m.F_DocMov, '')) AS documentos" + sql, p).get(0);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("movimientos", numero(f.get("movimientos")));
        m.put("piezas", numero(f.get("piezas")));
        m.put("importe", numero(f.get("importe")));
        m.put("claves", numero(f.get("claves")));
        m.put("documentos", numero(f.get("documentos")));
        return m;
    }

    /** Renglones como mapas; los números van como número en el JSON. */
    private List<Map<String, Object>> filas(String sql, Object[] p) throws SQLException {
        List<Fila> l = Consultas.lista(c, sql, p);
        List<Map<String, Object>> r = new ArrayList<>(l.size());
        for (Fila f : l) {
            Map<String, Object> m = new LinkedHashMap<>();
            for (String k : f.etiquetas()) {
                String v = f.get(k);
                m.put(k, NUMERICAS.contains(k) ? numero(v) : v);
            }
            r.add(m);
        }
        return r;
    }

    private static final java.util.Set<String> NUMERICAS = java.util.Set.of("movimientos", "piezas", "importe", "concepto");

    static Number numero(String v) {
        if (v == null || v.isBlank()) {
            return 0;
        }
        java.math.BigDecimal d = new java.math.BigDecimal(v.trim());
        return d.scale() <= 0 || d.stripTrailingZeros().scale() <= 0 ? (Number) d.longValue() : (Number) d.doubleValue();
    }
}
