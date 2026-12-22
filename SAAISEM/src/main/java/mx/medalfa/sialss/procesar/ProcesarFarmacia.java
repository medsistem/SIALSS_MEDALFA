/*
 * Document   : ProcesarFarmacia
 * Created on : 21/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.procesar;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Procesar Farmacia (Almacén › PROCESAR), como en SIALSS IMSS: los requerimientos de las unidades llegan a
 * {@code tb_unireq} como CARGADO XLX (estatus 6, Carga de Requerimiento) o RECIBIDO (5, farmacia) y solo se pueden
 * remisionar después de procesarlos (estatus 0 PROCESADO). Se procesan por grupo: unidad, fecha de entrega, estatus y
 * tipo de insumo (controlado, APE, red fría o normal, según tb_controlados, tb_ape y tb_redfria).
 * <p>
 * Todas las consultas son parametrizadas; los valores de estatus y tipo son números revisados aquí.
 */
public final class ProcesarFarmacia {

    /** Estatus de tb_unireq.F_Status. */
    public static final int PROCESADO = 0;
    public static final int REEMPLAZADO = 1;
    public static final int REMISIONADO = 2;
    public static final int CANCELADO = 3;
    public static final int RECIBIDO = 5;
    public static final int CARGADO_XLX = 6;

    /** Tope de grupos que regresa la consulta. */
    public static final int MAXIMO = 2000;

    /** Tipo de insumo de la clave: 4 controlado, 3 APE, 2 red fría, 1 normal (mismo orden que IMSS). */
    static final String TIPO_MED = "CASE WHEN EXISTS (SELECT 1 FROM tb_controlados x WHERE x.F_ClaPro = ur.F_ClaPro) THEN 4"
            + " WHEN EXISTS (SELECT 1 FROM tb_ape x WHERE x.F_ClaPro = ur.F_ClaPro) THEN 3"
            + " WHEN EXISTS (SELECT 1 FROM tb_redfria x WHERE x.F_ClaPro = ur.F_ClaPro) THEN 2 ELSE 1 END";

    private ProcesarFarmacia() {
    }

    /** Qué estatus muestra la lista. */
    public enum Filtro {
        PENDIENTES("5,6"), PROCESADOS("0"), TODOS("0,5,6");

        final String estatus;

        Filtro(String estatus) {
            this.estatus = estatus;
        }

        public static Filtro de(String texto) {
            for (Filtro f : values()) {
                if (f.name().equalsIgnoreCase(texto == null ? "" : texto.trim())) {
                    return f;
                }
            }
            return PENDIENTES;
        }
    }

    /** Un grupo de la lista: lo que se procesa con un clic. */
    public record Grupo(String unidad, String nombre, String tipoUnidad, int estatus, String estatusTexto,
            String fechaCarga, String fechaEntrega, int claves, long piezas, int tipoMed, String tipoMedTexto,
            int tipoReq, String tipoReqTexto, boolean procesable) {
    }

    /** Un renglón del detalle (descarga del grupo). */
    public record Detalle(String unidad, String nombre, String fechaCarga, String clave, String descripcion,
            int solicitado, String fechaEntrega) {
    }

    /** Filtros de la consulta; las fechas ya revisadas (null = sin filtro). */
    public record Filtros(String unidad, LocalDate entregaDesde, LocalDate entregaHasta, LocalDate cargaDesde,
            LocalDate cargaHasta, Filtro estatus) {
    }

    public static String estatusTexto(int estatus) {
        return switch (estatus) {
            case CARGADO_XLX -> "CARGADO XLX";
            case RECIBIDO -> "RECIBIDO";
            case CANCELADO -> "CANCELADO";
            case REMISIONADO -> "REMISIONADO";
            case REEMPLAZADO -> "REEMPLAZADO";
            case PROCESADO -> "PROCESADO";
            default -> "INDEFINIDO";
        };
    }

    public static String tipoMedTexto(int tipo) {
        return switch (tipo) {
            case 4 -> "Controlado";
            case 3 -> "APE";
            case 2 -> "Red fría";
            default -> "Normal";
        };
    }

    /** 1 = farmacia (RECIBIDO), 2 = archivo Excel (lo demás), como IMSS. */
    public static int tipoReq(int estatus) {
        return estatus == RECIBIDO ? 1 : 2;
    }

    public static String tipoReqTexto(int tipoReq) {
        return tipoReq == 1 ? "Farmacia" : "Excel";
    }

    /** Solo lo cargado o recibido se procesa. */
    public static boolean procesable(int estatus) {
        return estatus == CARGADO_XLX || estatus == RECIBIDO;
    }

    /** Fecha aaaa-mm-dd o null si viene vacía. */
    public static LocalDate fecha(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La " + campo + " no es una fecha válida.");
        }
    }

    /** Revisa un rango: las dos fechas o ninguna, y la primera no después de la segunda. */
    public static void rango(LocalDate desde, LocalDate hasta, String campo) {
        if ((desde == null) != (hasta == null)) {
            throw new IllegalArgumentException("Indique las dos fechas de " + campo + " o ninguna.");
        }
        if (desde != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("En " + campo + ", la primera fecha es posterior a la segunda.");
        }
    }

    /** Clave de unidad: letras, números, punto y guion (como tb_uniatn.F_ClaCli), hasta 10. */
    public static String unidad(String texto) {
        String u = texto == null ? "" : texto.trim();
        if (u.isEmpty()) {
            return null;
        }
        if (u.length() > 10 || !u.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException("La clave de unidad no es válida.");
        }
        return u;
    }

    static String sqlLista(Filtros f) {
        StringBuilder sql = new StringBuilder("SELECT ur.F_ClaUni, ua.F_NomCli, IFNULL(tu.F_NomeUnidad, ''), ur.F_Status, "
                + "DATE_FORMAT(MIN(ur.F_FecCarg), '%Y-%m-%d'), DATE_FORMAT(ur.F_Fecha, '%Y-%m-%d'), COUNT(DISTINCT ur.F_ClaPro), "
                + "SUM(ur.F_Solicitado), " + TIPO_MED + " AS tipo_med "
                + "FROM tb_unireq ur INNER JOIN tb_uniatn ua ON ua.F_ClaCli = ur.F_ClaUni "
                + "LEFT JOIN tb_tipunidad tu ON tu.F_idTipUni = ua.F_Tipo "
                + "WHERE ua.F_StsCli = 'A' AND ur.F_Status IN (" + f.estatus().estatus + ")");
        if (f.unidad() != null) {
            sql.append(" AND ur.F_ClaUni = ?");
        }
        if (f.entregaDesde() != null) {
            sql.append(" AND ur.F_Fecha BETWEEN ? AND ?");
        }
        if (f.cargaDesde() != null) {
            sql.append(" AND ur.F_FecCarg BETWEEN ? AND ?");
        }
        sql.append(" GROUP BY ur.F_ClaUni, ur.F_Fecha, ur.F_Status, tipo_med"
                + " ORDER BY ur.F_Fecha, ur.F_ClaUni, tipo_med LIMIT ").append(MAXIMO + 1);
        return sql.toString();
    }

    public static List<Grupo> lista(Connection c, Filtros f) throws SQLException {
        List<Grupo> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sqlLista(f))) {
            int i = 1;
            if (f.unidad() != null) {
                ps.setString(i++, f.unidad());
            }
            if (f.entregaDesde() != null) {
                ps.setDate(i++, Date.valueOf(f.entregaDesde()));
                ps.setDate(i++, Date.valueOf(f.entregaHasta()));
            }
            if (f.cargaDesde() != null) {
                ps.setDate(i++, Date.valueOf(f.cargaDesde()));
                ps.setDate(i++, Date.valueOf(f.cargaHasta()));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int estatus = rs.getInt(4);
                    int tipoMed = rs.getInt(9);
                    int tipoReq = tipoReq(estatus);
                    r.add(new Grupo(rs.getString(1), texto(rs.getString(2)), texto(rs.getString(3)), estatus,
                            estatusTexto(estatus), rs.getString(5), rs.getString(6), rs.getInt(7), rs.getLong(8),
                            tipoMed, tipoMedTexto(tipoMed), tipoReq, tipoReqTexto(tipoReq), procesable(estatus)));
                }
            }
        }
        return r;
    }

    /** Unidades activas con requerimientos cargados, recibidos o procesados (para el filtro). */
    public static List<String[]> unidades(Connection c) throws SQLException {
        List<String[]> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT ur.F_ClaUni, MAX(ua.F_NomCli) FROM tb_unireq ur "
                + "INNER JOIN tb_uniatn ua ON ua.F_ClaCli = ur.F_ClaUni "
                + "WHERE ua.F_StsCli = 'A' AND ur.F_Status IN (0, 5, 6) GROUP BY ur.F_ClaUni ORDER BY ur.F_ClaUni");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                r.add(new String[]{rs.getString(1), texto(rs.getString(2))});
            }
        }
        return r;
    }

    /** Detalle de un grupo para la descarga. */
    public static List<Detalle> detalle(Connection c, String unidad, LocalDate entrega, int estatus, int tipoMed)
            throws SQLException {
        List<Detalle> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT ur.F_ClaUni, ua.F_NomCli, DATE_FORMAT(ur.F_FecCarg, '%Y-%m-%d'), "
                + "ur.F_ClaPro, IFNULL(m.F_DesPro, ''), ur.F_Solicitado, DATE_FORMAT(ur.F_Fecha, '%Y-%m-%d') "
                + "FROM tb_unireq ur INNER JOIN tb_uniatn ua ON ua.F_ClaCli = ur.F_ClaUni "
                + "LEFT JOIN tb_medica m ON m.F_ClaPro = ur.F_ClaPro "
                + "WHERE ur.F_ClaUni = ? AND ur.F_Fecha = ? AND ur.F_Status = ? AND " + TIPO_MED + " = ? "
                + "ORDER BY ur.F_ClaPro")) {
            ps.setString(1, unidad);
            ps.setDate(2, Date.valueOf(entrega));
            ps.setInt(3, estatus);
            ps.setInt(4, tipoMed);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    r.add(new Detalle(rs.getString(1), texto(rs.getString(2)), rs.getString(3), rs.getString(4),
                            texto(rs.getString(5)), rs.getInt(6), rs.getString(7)));
                }
            }
        }
        return r;
    }

    /**
     * Pasa a PROCESADO (0) los renglones del grupo que siguen cargados o recibidos. Bloquea los renglones mientras
     * tanto: si otro usuario ya lo procesó, regresa 0 y no cambia nada.
     *
     * @return renglones procesados
     */
    public static int procesar(Connection c, String unidad, LocalDate entrega, int estatus, int tipoMed) throws SQLException {
        if (!procesable(estatus)) {
            throw new IllegalArgumentException("Solo se procesa lo que está CARGADO XLX o RECIBIDO.");
        }
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            List<Integer> ids = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT ur.F_IdReq FROM tb_unireq ur "
                    + "WHERE ur.F_ClaUni = ? AND ur.F_Fecha = ? AND ur.F_Status = ? AND " + TIPO_MED + " = ? FOR UPDATE")) {
                ps.setString(1, unidad);
                ps.setDate(2, Date.valueOf(entrega));
                ps.setInt(3, estatus);
                ps.setInt(4, tipoMed);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ids.add(rs.getInt(1));
                    }
                }
            }
            if (!ids.isEmpty()) {
                try (PreparedStatement up = c.prepareStatement(
                        "UPDATE tb_unireq SET F_Status = " + PROCESADO + " WHERE F_IdReq = ? AND F_Status = ?")) {
                    for (int id : ids) {
                        up.setInt(1, id);
                        up.setInt(2, estatus);
                        up.addBatch();
                    }
                    up.executeBatch();
                }
            }
            c.commit();
            return ids.size();
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
    }

    static String texto(String t) {
        return t == null ? "" : t.trim();
    }
}
