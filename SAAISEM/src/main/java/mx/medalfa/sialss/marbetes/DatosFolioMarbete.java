/*
 * Document   : DatosFolioMarbete
 * Created on : 22/12/2026
 * Author     : sistemas_cedis
 * Updated on : 22/12/2026
 */
package mx.medalfa.sialss.marbetes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Datos para llenar solos los campos de Marbetes Surtido (Marbetes/genMarbete.jsp) con solo el folio: en qué proyectos
 * existe la remisión, la ruta sugerida (Urgente si la observación de la remisión lo dice, si no Ruta Ordinaria), el
 * número de ruta (el día de entrega, como ya lo toma el guardado cuando va vacío) y un aproximado de marbetes.
 * <p>
 * El aproximado es una caja por cada empaque completo o incompleto de cada renglón surtido: piezas surtidas entre piezas
 * por caja del lote (tb_compra.F_Pz). Un renglón sin piezas por caja cuenta como una caja. Nunca es menor que 1.
 */
public final class DatosFolioMarbete {

    /** Valores del select Ruta de la pantalla. */
    public static final String RUTA_ORDINARIA = "1";
    public static final String RUTA_URGENTE = "3";

    private DatosFolioMarbete() {
    }

    /** Cajas de un renglón: piezas entre piezas por caja, hacia arriba; sin dato de caja, 1. Sin piezas, 0. */
    public static int cajas(long piezas, long piezasPorCaja) {
        if (piezas <= 0) {
            return 0;
        }
        if (piezasPorCaja <= 0) {
            return 1;
        }
        return (int) Math.min(Integer.MAX_VALUE, (piezas + piezasPorCaja - 1) / piezasPorCaja);
    }

    /** Lo más que acepta el campo Número de marbetes (4 dígitos). */
    public static final int MAXIMO = 9999;

    /** El aproximado va de 1 (la pantalla no acepta 0 ni negativos) a {@link #MAXIMO}. */
    public static int aproximado(int sumaCajas) {
        return Math.min(MAXIMO, Math.max(1, sumaCajas));
    }

    /** "3" si la observación de la remisión dice urgente; si no, "1". */
    public static String ruta(String tipoObservacion) {
        String t = tipoObservacion == null ? "" : tipoObservacion.toUpperCase(Locale.ROOT);
        return t.contains("URGENT") ? RUTA_URGENTE : RUTA_ORDINARIA;
    }

    /**
     * Proyectos donde existe el folio, cada uno con: proyecto, nombre, unidad, rutaN, ruta y marbetes.
     */
    public static List<Map<String, Object>> buscar(Connection c, int folio) throws SQLException {
        String sql = "SELECT f.F_Proyecto, IFNULL(p.F_DesProy, f.F_Proyecto) AS proyecto, "
                + " MAX(u.F_NomCli) AS unidad, DAY(MAX(f.F_FecEnt)) AS dia, "
                + " (SELECT MAX(o.F_Tipo) FROM tb_obserfact o WHERE o.F_IdFact = f.F_ClaDoc AND o.F_Proyecto = f.F_Proyecto) AS tipo "
                + "FROM tb_factura f "
                + "LEFT JOIN tb_proyectos p ON p.F_Id = f.F_Proyecto "
                + "LEFT JOIN tb_uniatn u ON u.F_ClaCli = f.F_ClaCli "
                + "WHERE f.F_ClaDoc = ? GROUP BY f.F_Proyecto, p.F_DesProy ORDER BY f.F_Proyecto";
        List<Map<String, Object>> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, folio);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("proyecto", rs.getInt(1));
                    m.put("nombre", rs.getString(2));
                    m.put("unidad", rs.getString(3) == null ? "" : rs.getString(3));
                    m.put("ruta", rs.getObject(4) == null ? "" : String.valueOf(rs.getInt(4)));
                    m.put("rutaN", ruta(rs.getString(5)));
                    r.add(m);
                }
            }
        }
        // Cajas por proyecto: renglones surtidos y piezas por caja del lote.
        String sqlCajas = "SELECT f.F_CantSur, IFNULL((SELECT MAX(c.F_Pz) FROM tb_compra c WHERE c.F_Lote = f.F_Lote), 0) "
                + "FROM tb_factura f WHERE f.F_ClaDoc = ? AND f.F_Proyecto = ? AND f.F_CantSur > 0";
        for (Map<String, Object> m : r) {
            int suma = 0;
            try (PreparedStatement ps = c.prepareStatement(sqlCajas)) {
                ps.setInt(1, folio);
                ps.setInt(2, (Integer) m.get("proyecto"));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        long s = (long) suma + cajas(rs.getLong(1), rs.getLong(2));
                        suma = (int) Math.min(Integer.MAX_VALUE, s);
                    }
                }
            }
            m.put("marbetes", aproximado(suma));
        }
        return r;
    }
}
