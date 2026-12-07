/*
 * Document   : RedistribucionVarios
 * Created on : 07/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import Correo.CorreoConfirmaAT;
import com.gnk.impl.RedistribucionDaoImpl;
import java.io.Serializable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.config.PermisosUsuario;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Redistribución de varios lotes a la vez (Redistribución HH › Por clave de insumo y Carga de Redistribución por
 * Excel). Cada movimiento saca piezas de un lote (tb_lote.F_IdLote) y las pone en otra ubicación del mismo proyecto,
 * con los mismos registros que RedistribucionDaoImpl: kardex concepto 1000 (salida -1 en la ubicación anterior y
 * entrada +1 en la nueva, mismo folio) y existencia sumada al lote del mismo folio, proveedor y proyecto en la
 * ubicación nueva (o un renglón nuevo con sus datos). Todo en una transacción: si un movimiento no pasa, no se
 * guarda ninguno. Después del commit: orden a Modula (MODULA/MODULA2) y correo de las ubicaciones que avisan.
 */
public final class RedistribucionVarios {

    private static final Logger LOG = Logger.getLogger(RedistribucionVarios.class.getName());

    /** Máximo de movimientos por confirmación (pantalla y Excel). */
    public static final int MAXIMO = 5000;

    /**
     * Lo que pide el usuario: cuántas piezas del lote y a qué ubicación (F_ClaUbi o su código de barras). El motivo es
     * obligatorio si la ubicación nueva es de merma, destrucción, cuarentena o resguardo, y queda en el kardex.
     */
    public record Movimiento(int idLote, int cantidad, String destino, String motivo) implements Serializable {
        public Movimiento(int idLote, int cantidad, String destino) {
            this(idLote, cantidad, destino, "");
        }
    }

    /** Un lote con lo necesario para revisar y mover. */
    public record Lote(int idLote, String clave, String descripcion, String lote, String caducidad, String caducidadIso,
                       int existencia, int apartado, int folio, String ubicacion, String desUbicacion, String cbUbicacion,
                       String origen, String desOrigen, int proyecto, String desProyecto, boolean controlado,
                       Integer proveedor, String cbLote) implements Serializable {

        public int disponible() {
            return Math.max(0, existencia - apartado);
        }
    }

    static final String LOTE = "SELECT l.F_IdLote, l.F_ClaPro, m.F_DesPro, l.F_ClaLot, DATE_FORMAT(l.F_FecCad, '%d/%m/%Y') AS cad, "
            + "DATE_FORMAT(l.F_FecCad, '%Y-%m-%d') AS cadIso, l.F_ExiLot, "
            + "IFNULL((SELECT SUM(t.F_Cant) FROM tb_facttemp t WHERE t.F_IdLot = l.F_IdLote AND t.F_StsFact < 5), 0) AS apartado, "
            + "l.F_FolLot, l.F_Ubica, u.F_DesUbi, u.F_Cb, l.F_Origen, IFNULL(o.F_DesOri, '') AS desOri, l.F_Proyecto, "
            + "IFNULL(p.F_DesProy, '') AS desProy, EXISTS (SELECT 1 FROM tb_controlados c WHERE c.F_ClaPro = l.F_ClaPro) AS controlado, "
            + "l.F_ClaPrv, l.F_Cb AS cbLote "
            + "FROM tb_lote l JOIN tb_medica m ON m.F_ClaPro = l.F_ClaPro JOIN tb_ubica u ON u.F_ClaUbi = l.F_Ubica "
            + "LEFT JOIN tb_proyectos p ON p.F_Id = l.F_Proyecto LEFT JOIN tb_origen o ON o.F_ClaOri = l.F_Origen ";

    private static final String ORDEN = " ORDER BY l.F_ClaPro, l.F_FecCad, l.F_ClaLot, l.F_Ubica";

    private RedistribucionVarios() {
    }

    // ------------------------------------------------------------------ consultas para la pantalla

    /** Claves que empiezan o contienen el texto (o cuya descripción lo contiene), con su existencia; máx. 20. */
    public static List<Map<String, Object>> buscarClaves(Connection c, String texto) throws SQLException {
        String t = texto == null ? "" : texto.trim();
        List<Map<String, Object>> r = new ArrayList<>();
        if (t.isEmpty()) {
            return r;
        }
        for (Fila f : Consultas.lista(c, "SELECT m.F_ClaPro, m.F_DesPro, "
                + "IFNULL((SELECT SUM(l.F_ExiLot) FROM tb_lote l WHERE l.F_ClaPro = m.F_ClaPro AND l.F_ExiLot > 0), 0) AS exi "
                + "FROM tb_medica m WHERE m.F_ClaPro LIKE ? OR m.F_DesPro LIKE ? "
                + "ORDER BY m.F_ClaPro LIKE ? DESC, exi > 0 DESC, m.F_ClaPro LIMIT 20",
                "%" + t + "%", "%" + t + "%", t + "%")) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("clave", f.get(1));
            m.put("descripcion", f.get(2));
            m.put("existencia", f.entero(3));
            r.add(m);
        }
        return r;
    }

    /** Ubicaciones cuya clave o código de barras contiene el texto; máx. 20. */
    public static List<Map<String, Object>> buscarUbicaciones(Connection c, String texto) throws SQLException {
        String t = texto == null ? "" : texto.trim();
        List<Map<String, Object>> r = new ArrayList<>();
        if (t.isEmpty()) {
            return r;
        }
        for (Fila f : Consultas.lista(c, "SELECT F_ClaUbi, F_DesUbi, F_Cb FROM tb_ubica "
                + "WHERE IFNULL(Estatus, 1) = 1 AND (F_ClaUbi LIKE ? OR F_DesUbi LIKE ? OR F_Cb = ?) "
                + "ORDER BY F_ClaUbi LIKE ? DESC, F_ClaUbi LIMIT 20", "%" + t + "%", "%" + t + "%", t, t + "%")) {
            r.add(Map.of("ubicacion", f.get(1), "descripcion", f.get(2), "cb", f.get(3)));
        }
        return r;
    }

    /**
     * Lotes con existencia de las claves (o con ese número de lote, como la pantalla anterior), fuera de crossdock.
     * Cada uno lleva si el usuario lo puede mover y por qué no.
     */
    public static List<Map<String, Object>> lotesDeClaves(Connection c, List<String> claves, String usuario) throws SQLException {
        if (claves.isEmpty()) {
            return List.of();
        }
        List<String> crossdock = crossdock(c);
        String sql = LOTE + "WHERE l.F_ExiLot > 0 AND (l.F_ClaPro IN (" + Consultas.marcas(claves.size()) + ") OR l.F_ClaLot IN ("
                + Consultas.marcas(claves.size()) + "))"
                + (crossdock.isEmpty() ? "" : " AND l.F_Ubica NOT IN (" + Consultas.marcas(crossdock.size()) + ")") + ORDEN + " LIMIT 2000";
        return aMapas(leer(c, sql, claves, claves, crossdock), PermisosUsuario.de(c, usuario));
    }

    /** Lo que está por ubicar (ubicación con código de barras 3103), como el botón "Por Ubicar" de antes. */
    public static List<Map<String, Object>> lotesPorUbicar(Connection c, String usuario) throws SQLException {
        return aMapas(leer(c, LOTE + "WHERE l.F_ExiLot > 0 AND u.F_Cb = 3103" + ORDEN + " LIMIT 2000"), PermisosUsuario.de(c, usuario));
    }

    private static List<Map<String, Object>> aMapas(List<Lote> lotes, Set<String> permisos) {
        List<Map<String, Object>> r = new ArrayList<>();
        for (Lote l : lotes) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.idLote());
            m.put("clave", l.clave());
            m.put("descripcion", l.descripcion());
            m.put("lote", l.lote());
            m.put("caducidad", l.caducidad());
            m.put("caducidadIso", l.caducidadIso());
            m.put("existencia", l.existencia());
            m.put("apartado", l.apartado());
            m.put("disponible", l.disponible());
            m.put("folio", l.folio());
            m.put("cbLote", l.cbLote());
            m.put("ubicacion", l.ubicacion());
            m.put("desUbicacion", l.desUbicacion());
            m.put("cbUbicacion", l.cbUbicacion());
            m.put("origen", l.desOrigen());
            m.put("proyecto", l.proyecto());
            m.put("desProyecto", l.desProyecto());
            m.put("controlado", l.controlado());
            String no = ReglasRedistribucion.motivoOrigen(l.desUbicacion(), l.origen(), permisos);
            if (no == null && l.disponible() <= 0) {
                no = "todas las piezas están apartadas";
            }
            m.put("noMovible", no);
            r.add(m);
        }
        return r;
    }

    // ------------------------------------------------------------------ revisar y guardar

    /** Resultado de revisar: errores por movimiento (con su número) y, si no hay, lo que se va a mover. */
    public record Revision(List<String> errores, List<Detalle> detalle) implements Serializable {
        public boolean valida() {
            return errores.isEmpty() && !detalle.isEmpty();
        }

        /** ¿Algún movimiento va a merma, destrucción, cuarentena o resguardo? Entonces se pide la contraseña. */
        public boolean pideContrasena() {
            return detalle.stream().anyMatch(Detalle::conMotivo);
        }
    }

    /**
     * Un movimiento ya revisado, con la ubicación nueva resuelta a F_ClaUbi; {@code conMotivo} si va a merma,
     * destrucción, cuarentena o resguardo ({@code motivo} es la observación del kardex).
     */
    public record Detalle(int numero, Lote lote, int cantidad, String destino, boolean conMotivo, String motivo)
            implements Serializable {
    }

    /** La ubicación (clave, descripción y si pide motivo), para avisar en pantalla antes de agregar el movimiento. */
    public static Map<String, Object> ubicacion(Connection c, String texto) throws SQLException {
        String u = resolverUbicacion(c, texto, new HashMap<>());
        if (u == null) {
            return null;
        }
        String des = descripcion(c, u, new HashMap<>());
        return Map.of("ubicacion", u, "descripcion", des, "pideMotivo", ReglasRedistribucion.pideMotivo(u, des));
    }

    /**
     * Revisa todos los movimientos sin escribir. {@code etiqueta} es "Renglón" (Excel) o "Movimiento" (pantalla);
     * {@code numeros} da el número de cada uno (renglón de Excel), o null para 1, 2, 3…
     * {@code proyectoUnico}: si no es null, todos los lotes deben ser de ese proyecto (Excel).
     */
    public static Revision revisar(Connection c, List<Movimiento> movimientos, List<Integer> numeros, String etiqueta,
                                   String usuario, Integer proyectoUnico, boolean bloquear) throws SQLException {
        List<String> errores = new ArrayList<>();
        List<Detalle> detalle = new ArrayList<>();
        if (movimientos.isEmpty()) {
            errores.add("No hay movimientos que confirmar.");
            return new Revision(errores, detalle);
        }
        if (movimientos.size() > MAXIMO) {
            errores.add("Son " + movimientos.size() + " movimientos; el máximo es " + MAXIMO + ".");
            return new Revision(errores, detalle);
        }
        List<Integer> ids = movimientos.stream().map(Movimiento::idLote).distinct().toList();
        Map<Integer, Lote> lotes = new HashMap<>();
        for (Lote l : leer(c, LOTE + "WHERE l.F_IdLote IN (" + Consultas.marcas(ids.size()) + ")" + (bloquear ? " FOR UPDATE" : ""), ids)) {
            lotes.put(l.idLote(), l);
        }
        List<String> crossdock = crossdock(c);
        Set<String> permisos = PermisosUsuario.de(c, usuario);
        Map<String, Integer> abreviaturas = abreviaturas(c);
        Map<String, String> ubicaciones = new HashMap<>();
        Map<String, String> descripciones = new HashMap<>();
        Map<Integer, Integer> usado = new HashMap<>();
        for (int i = 0; i < movimientos.size(); i++) {
            Movimiento mv = movimientos.get(i);
            int numero = numeros == null ? i + 1 : numeros.get(i);
            String quien = etiqueta + " " + numero + ": ";
            Lote l = lotes.get(mv.idLote());
            if (l == null) {
                errores.add(quien + "el lote ya no existe.");
                continue;
            }
            String id = l.clave() + " lote " + l.lote() + " en " + l.ubicacion();
            List<String> mal = new ArrayList<>();
            if (crossdock.contains(l.ubicacion())) {
                mal.add("está en crossdock (" + l.ubicacion() + ") y se mueve desde Crossdock");
            }
            String no = ReglasRedistribucion.motivoOrigen(l.desUbicacion(), l.origen(), permisos);
            if (no != null) {
                mal.add(no);
            }
            if (proyectoUnico != null && l.proyecto() != proyectoUnico) {
                mal.add("es del proyecto " + l.desProyecto() + " y el archivo es de otro proyecto");
            }
            if (mv.cantidad() <= 0) {
                mal.add("la cantidad debe ser mayor a 0");
            }
            String destino = resolverUbicacion(c, mv.destino(), ubicaciones);
            boolean conMotivo = false;
            String motivo = mv.motivo() == null ? "" : mv.motivo().trim().replaceAll("\\s+", " ");
            if (destino == null) {
                mal.add("la ubicación nueva \"" + (mv.destino() == null ? "" : mv.destino().trim()) + "\" no existe");
            } else {
                no = ReglasRedistribucion.motivoDestino(destino, l.ubicacion(), l.cbUbicacion(), l.controlado(), permisos);
                if (no != null) {
                    mal.add(no);
                }
                no = ReglasRedistribucion.motivoProyecto(destino, l.proyecto(), l.desProyecto(), abreviaturas);
                if (no != null) {
                    mal.add(no);
                }
                conMotivo = ReglasRedistribucion.pideMotivo(destino, descripcion(c, destino, descripciones));
                if (conMotivo) {
                    no = ReglasRedistribucion.motivoInvalido(motivo, destino);
                    if (no != null) {
                        mal.add(no);
                    }
                }
            }
            if (!conMotivo && motivo.length() > ReglasRedistribucion.MOTIVO_MAXIMO) {
                mal.add("el motivo tiene " + motivo.length() + " letras; el máximo es " + ReglasRedistribucion.MOTIVO_MAXIMO);
            }
            if (mv.cantidad() > 0) {
                int total = usado.merge(l.idLote(), mv.cantidad(), Integer::sum);
                if (total > l.disponible()) {
                    mal.add("se piden " + total + " piezas de este lote" + (total > mv.cantidad() ? " (sumando los movimientos anteriores)" : "")
                            + " y solo hay " + l.disponible() + " disponibles"
                            + (l.apartado() > 0 ? " (" + l.existencia() + " en existencia, " + l.apartado() + " apartadas)" : ""));
                }
            }
            if (!mal.isEmpty()) {
                errores.add(quien + id + ": " + String.join("; ", mal) + ".");
                continue;
            }
            detalle.add(new Detalle(numero, l, mv.cantidad(), destino, conMotivo, motivo));
        }
        return new Revision(errores, detalle);
    }

    /**
     * Guarda los movimientos en una transacción: vuelve a revisar con los lotes bloqueados (FOR UPDATE) para que otro
     * usuario no se adelante. Regresa el mensaje para el usuario; si algo no pasa, lanza la excepción y no guarda nada.
     */
    public static String aplicar(Connection c, List<Movimiento> movimientos, List<Integer> numeros, String etiqueta,
                                 String usuario, Integer proyectoUnico) throws SQLException {
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        Revision r;
        try {
            r = revisar(c, movimientos, numeros, etiqueta, usuario, proyectoUnico, true);
            if (!r.valida()) {
                throw ErrorBase.rechazo("No se guardó ningún movimiento. " + String.join(" ", r.errores()));
            }
            try (PreparedStatement kardex = c.prepareStatement("INSERT INTO tb_movinv (F_FecMov, F_DocMov, F_ConMov, F_ProMov, "
                    + "F_CantMov, F_CostMov, F_TotMov, F_SigMov, F_LotMov, F_UbiMov, F_ClaProve, F_hora, F_User, F_Comentarios) "
                    + "VALUES (CURDATE(), '0', 1000, ?, ?, 0, 0, ?, ?, ?, IFNULL((SELECT F_ClaOrg FROM tb_lote WHERE F_IdLote = ?), 0), CURTIME(), ?, ?)");
                 PreparedStatement salida = c.prepareStatement("UPDATE tb_lote SET F_ExiLot = F_ExiLot - ? WHERE F_IdLote = ? AND F_ExiLot >= ?");
                 PreparedStatement buscar = c.prepareStatement("SELECT F_IdLote FROM tb_lote WHERE F_FolLot = ? AND F_Ubica = ? "
                         + "AND F_ClaPrv <=> ? AND F_Proyecto = ? ORDER BY F_IdLote LIMIT 1 FOR UPDATE");
                 PreparedStatement sumar = c.prepareStatement("UPDATE tb_lote SET F_ExiLot = F_ExiLot + ? WHERE F_IdLote = ?");
                 PreparedStatement nuevo = c.prepareStatement("INSERT INTO tb_lote (F_ClaPro, F_ClaLot, F_FecCad, F_ExiLot, F_FolLot, "
                         + "F_ClaOrg, F_Ubica, F_FecFab, F_Cb, F_ClaMar, F_Origen, F_ClaPrv, F_tarima, F_Proyecto, F_Modelo, F_IdEstatus) "
                         + "SELECT F_ClaPro, F_ClaLot, F_FecCad, ?, F_FolLot, F_ClaOrg, ?, F_FecFab, F_Cb, F_ClaMar, F_Origen, F_ClaPrv, "
                         + "F_tarima, F_Proyecto, F_Modelo, F_IdEstatus FROM tb_lote WHERE F_IdLote = ?")) {
                for (Detalle d : r.detalle()) {
                    Lote l = d.lote();
                    salida.setInt(1, d.cantidad());
                    salida.setInt(2, l.idLote());
                    salida.setInt(3, d.cantidad());
                    if (salida.executeUpdate() != 1) {
                        throw ErrorBase.rechazo("No se guardó ningún movimiento. " + etiqueta + " " + d.numero()
                                + ": el lote " + l.lote() + " ya no tiene las piezas.");
                    }
                    movimiento(kardex, l, d.cantidad(), -1, l.ubicacion(), usuario, d.motivo());
                    movimiento(kardex, l, d.cantidad(), 1, d.destino(), usuario, d.motivo());
                    buscar.setInt(1, l.folio());
                    buscar.setString(2, d.destino());
                    buscar.setObject(3, l.proveedor());
                    buscar.setInt(4, l.proyecto());
                    Integer existente = null;
                    try (ResultSet rs = buscar.executeQuery()) {
                        if (rs.next()) {
                            existente = rs.getInt(1);
                        }
                    }
                    if (existente != null) {
                        sumar.setInt(1, d.cantidad());
                        sumar.setInt(2, existente);
                        sumar.executeUpdate();
                    } else {
                        nuevo.setInt(1, d.cantidad());
                        nuevo.setString(2, d.destino());
                        nuevo.setInt(3, l.idLote());
                        nuevo.executeUpdate();
                    }
                }
            }
            c.commit();
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
        despues(r.detalle(), usuario);
        int piezas = r.detalle().stream().mapToInt(Detalle::cantidad).sum();
        long claves = r.detalle().stream().map(d -> d.lote().clave()).distinct().count();
        return "Se aplicaron " + r.detalle().size() + (r.detalle().size() == 1 ? " movimiento" : " movimientos")
                + " (" + piezas + (piezas == 1 ? " pieza" : " piezas") + " de " + claves + (claves == 1 ? " clave" : " claves") + ").";
    }

    private static void movimiento(PreparedStatement ps, Lote l, int cantidad, int signo, String ubicacion, String usuario,
                                   String motivo) throws SQLException {
        ps.setString(8, motivo == null ? "" : motivo);
        ps.setString(1, l.clave());
        ps.setInt(2, cantidad);
        ps.setInt(3, signo);
        ps.setInt(4, l.folio());
        ps.setString(5, ubicacion);
        ps.setInt(6, l.idLote());
        ps.setString(7, usuario);
        ps.executeUpdate();
    }

    /** Lo que hacía RedistribucionDaoImpl después del commit: Modula y el correo. Un error aquí no deshace nada. */
    private static void despues(List<Detalle> detalle, String usuario) {
        for (Detalle d : detalle) {
            Lote l = d.lote();
            try {
                if (d.destino().equals("MODULA") || d.destino().equals("MODULA2")) {
                    RedistribucionDaoImpl.enviarModula(l.clave(), l.lote(), d.cantidad(), l.cbLote(), l.caducidadIso());
                }
                if (ReglasRedistribucion.avisaPorCorreo(d.destino(), l.ubicacion())) {
                    new CorreoConfirmaAT().enviaCorreoAT(l.clave(), d.cantidad(), d.destino(), usuario, l.desProyecto(),
                            l.lote(), l.ubicacion(), l.caducidadIso());
                }
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Aviso posterior de la redistribución del lote " + l.idLote(), e);
            }
        }
    }

    // ------------------------------------------------------------------ apoyo

    static List<Lote> leer(Connection c, String sql, Object... parametros) throws SQLException {
        List<Lote> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            Consultas.asignar(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int prv = rs.getInt("F_ClaPrv");
                    boolean prvNulo = rs.wasNull();
                    Lote l = new Lote(rs.getInt("F_IdLote"), rs.getString("F_ClaPro"), rs.getString("F_DesPro"),
                            rs.getString("F_ClaLot"), rs.getString("cad"), rs.getString("cadIso"), rs.getInt("F_ExiLot"),
                            rs.getInt("apartado"), rs.getInt("F_FolLot"), rs.getString("F_Ubica"), rs.getString("F_DesUbi"),
                            rs.getString("F_Cb"), rs.getString("F_Origen"), rs.getString("desOri"), rs.getInt("F_Proyecto"),
                            rs.getString("desProy"), rs.getBoolean("controlado"), prvNulo ? null : prv, rs.getString("cbLote"));
                    r.add(l);
                }
            }
        }
        return r;
    }

    /** Ubicaciones de crossdock (tb_ubicacrosdock trae una lista 'A', 'B', …): no se mueven desde aquí. */
    static List<String> crossdock(Connection c) throws SQLException {
        List<String> r = new ArrayList<>();
        for (Fila f : Consultas.lista(c, "SELECT F_Ubi FROM tb_ubicacrosdock")) {
            for (String s : String.valueOf(f.get(1)).split(",")) {
                String u = s.trim().replace("'", "");
                if (!u.isEmpty()) {
                    r.add(u);
                }
            }
        }
        return r;
    }

    /** Abreviatura de cada proyecto ("MDF") → F_Id, para reconocer sus ubicaciones propias. */
    static Map<String, Integer> abreviaturas(Connection c) throws SQLException {
        Map<String, Integer> r = new HashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT F_Id, F_Nomenclatura FROM tb_proyectos")) {
            String a = ReglasRedistribucion.abreviatura(f.get(2));
            if (!a.isEmpty()) {
                r.put(a, f.entero(1));
            }
        }
        return r;
    }

    /** F_DesUbi de una ubicación ya resuelta (vacío si no hay). */
    static String descripcion(Connection c, String claUbi, Map<String, String> cache) throws SQLException {
        String r = cache.get(claUbi);
        if (r == null) {
            List<Fila> f = Consultas.lista(c, "SELECT IFNULL(F_DesUbi, '') FROM tb_ubica WHERE F_ClaUbi = ?", claUbi);
            r = f.isEmpty() ? "" : f.get(0).get(1);
            cache.put(claUbi, r);
        }
        return r;
    }

    /** F_ClaUbi de lo que escribió o leyó el usuario (clave de ubicación o su código de barras), o null si no existe. */
    public static String resolverUbicacion(Connection c, String texto, Map<String, String> cache) throws SQLException {
        String t = texto == null ? "" : texto.trim();
        if (t.isEmpty()) {
            return null;
        }
        String llave = t.toUpperCase(Locale.ROOT);
        if (cache.containsKey(llave)) {
            return cache.get(llave);
        }
        String r = null;
        List<Fila> f = Consultas.lista(c, "SELECT F_ClaUbi FROM tb_ubica WHERE F_ClaUbi = ?", t);
        if (f.isEmpty() && t.matches("\\d{1,9}")) {
            f = Consultas.lista(c, "SELECT F_ClaUbi FROM tb_ubica WHERE F_Cb = ?", Integer.valueOf(t));
        }
        if (!f.isEmpty()) {
            r = f.get(0).get(1);
        }
        cache.put(llave, r);
        return r;
    }
}
