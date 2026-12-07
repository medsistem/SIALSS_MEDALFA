/*
 * Document   : TransferenciaProyectos
 * Created on : 07/12/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.inventario;

import java.io.Serializable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mx.medalfa.sialss.config.ErrorBase;
import mx.medalfa.sialss.config.PermisosUsuario;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;

/**
 * Transferencia entre Proyectos (pantalla hh/transferenciaProyectos.jsp y Carga de Transferencia por Excel). Cada
 * movimiento saca piezas de un lote (tb_lote.F_IdLote) y las pone en un renglón nuevo de tb_lote del otro proyecto con
 * folio de lote nuevo (tb_indice.F_IndLote), en la misma ubicación o en la que elija el usuario. Kardex: salida
 * concepto 60 con el folio anterior y entrada concepto 9 con el folio nuevo, los dos con el mismo documento
 * (tb_indice.F_IndMov) y el motivo en la observación (F_Comentarios). Todo en una transacción: si un movimiento no
 * pasa, no se guarda ninguno.
 */
public final class TransferenciaProyectos {

    public static final int MAXIMO = RedistribucionVarios.MAXIMO;

    /** Lo que pide el usuario. {@code destino} vacío = se queda en la ubicación que tiene. */
    public record Movimiento(int idLote, int cantidad, int proyecto, String destino, String motivo) implements Serializable {
    }

    /** Un movimiento revisado: proyecto nuevo con su nombre, ubicación resuelta (F_ClaUbi) y motivo limpio. */
    public record Detalle(int numero, RedistribucionVarios.Lote lote, int cantidad, int proyecto, String desProyecto,
                          String destino, String motivo) implements Serializable {
    }

    public record Revision(List<String> errores, List<Detalle> detalle) implements Serializable {
        public boolean valida() {
            return errores.isEmpty() && !detalle.isEmpty();
        }
    }

    private TransferenciaProyectos() {
    }

    /** Proyectos (F_Id → F_DesProy) en orden. */
    public static Map<Integer, String> proyectos(Connection c) throws SQLException {
        Map<Integer, String> r = new LinkedHashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT F_Id, F_DesProy FROM tb_proyectos ORDER BY F_Id")) {
            r.put(f.entero(1), f.get(2));
        }
        return r;
    }

    /**
     * Revisa sin escribir. {@code etiqueta} es "Renglón" (Excel) o "Movimiento" (pantalla); {@code numeros} da el
     * número de cada uno, o null para 1, 2, 3…
     */
    public static Revision revisar(Connection c, List<Movimiento> movimientos, List<Integer> numeros, String etiqueta,
                                   String usuario, boolean bloquear) throws SQLException {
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
        Map<Integer, RedistribucionVarios.Lote> lotes = new HashMap<>();
        for (RedistribucionVarios.Lote l : RedistribucionVarios.leer(c, RedistribucionVarios.LOTE + "WHERE l.F_IdLote IN ("
                + Consultas.marcas(ids.size()) + ")" + (bloquear ? " FOR UPDATE" : ""), ids)) {
            lotes.put(l.idLote(), l);
        }
        Map<Integer, String> proyectos = proyectos(c);
        Map<Integer, String> campos = campos(c);
        List<String> crossdock = RedistribucionVarios.crossdock(c);
        Set<String> permisos = PermisosUsuario.de(c, usuario);
        Map<String, Integer> abreviaturas = RedistribucionVarios.abreviaturas(c);
        Map<String, String> ubicaciones = new HashMap<>();
        Map<String, Boolean> catalogo = new HashMap<>();
        Map<Integer, Integer> usado = new HashMap<>();
        for (int i = 0; i < movimientos.size(); i++) {
            Movimiento mv = movimientos.get(i);
            int numero = numeros == null ? i + 1 : numeros.get(i);
            RedistribucionVarios.Lote l = lotes.get(mv.idLote());
            if (l == null) {
                errores.add(etiqueta + " " + numero + ": el lote ya no existe.");
                continue;
            }
            List<String> mal = new ArrayList<>();
            if (crossdock.contains(l.ubicacion())) {
                mal.add("está en crossdock (" + l.ubicacion() + ")");
            }
            String no = ReglasRedistribucion.motivoOrigen(l.desUbicacion(), l.origen(), permisos);
            if (no != null) {
                mal.add(no);
            }
            if (mv.cantidad() <= 0) {
                mal.add("la cantidad debe ser mayor a 0");
            }
            String nombreNuevo = proyectos.get(mv.proyecto());
            no = ReglasTransferencia.motivoProyecto(l.proyecto(), mv.proyecto(), nombreNuevo);
            if (no != null) {
                mal.add(no);
            } else {
                no = ReglasTransferencia.motivoCatalogo(enCatalogo(c, campos.get(mv.proyecto()), l.clave(), catalogo),
                        l.clave(), nombreNuevo);
                if (no != null) {
                    mal.add(no);
                }
            }
            String pedido = mv.destino() == null ? "" : mv.destino().trim();
            String destino = pedido.isEmpty() ? l.ubicacion() : RedistribucionVarios.resolverUbicacion(c, pedido, ubicaciones);
            if (destino == null) {
                mal.add("la ubicación \"" + pedido + "\" no existe");
            } else {
                if (nombreNuevo != null) {
                    no = ReglasTransferencia.motivoUbicacion(destino, mv.proyecto(), nombreNuevo, abreviaturas);
                    if (no != null) {
                        mal.add(no);
                    }
                }
                if (!destino.equalsIgnoreCase(l.ubicacion())) {
                    no = ReglasRedistribucion.motivoDestino(destino, l.ubicacion(), l.cbUbicacion(), l.controlado(), permisos);
                    if (no != null) {
                        mal.add(no);
                    }
                }
            }
            String motivo = mv.motivo() == null ? "" : mv.motivo().trim().replaceAll("\\s+", " ");
            no = ReglasTransferencia.motivoInvalido(motivo);
            if (no != null) {
                mal.add(no);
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
                errores.add(etiqueta + " " + numero + ": " + l.clave() + " lote " + l.lote() + " de " + l.desProyecto()
                        + " en " + l.ubicacion() + ": " + String.join("; ", mal) + ".");
                continue;
            }
            detalle.add(new Detalle(numero, l, mv.cantidad(), mv.proyecto(), nombreNuevo, destino, motivo));
        }
        return new Revision(errores, detalle);
    }

    /**
     * Guarda en una transacción, revisando otra vez con los lotes bloqueados. Un folio nuevo por lote, proyecto y
     * ubicación (si el mismo lote va dos veces al mismo lugar, se suma en el mismo renglón nuevo).
     */
    public static String aplicar(Connection c, List<Movimiento> movimientos, List<Integer> numeros, String etiqueta,
                                 String usuario) throws SQLException {
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        Revision r;
        int documento;
        LinkedHashSet<Integer> folios = new LinkedHashSet<>();
        try {
            r = revisar(c, movimientos, numeros, etiqueta, usuario, true);
            if (!r.valida()) {
                throw ErrorBase.rechazo("No se guardó ninguna transferencia. " + String.join(" ", r.errores()));
            }
            documento = Folios.siguienteDocumento(c);
            Map<String, int[]> nuevos = new HashMap<>();
            try (PreparedStatement kardex = c.prepareStatement("INSERT INTO tb_movinv (F_FecMov, F_DocMov, F_ConMov, F_ProMov, "
                    + "F_CantMov, F_CostMov, F_TotMov, F_SigMov, F_LotMov, F_UbiMov, F_ClaProve, F_hora, F_User, F_Comentarios) "
                    + "VALUES (CURDATE(), ?, ?, ?, ?, 0, 0, ?, ?, ?, IFNULL((SELECT F_ClaOrg FROM tb_lote WHERE F_IdLote = ?), 0), CURTIME(), ?, ?)");
                 PreparedStatement salida = c.prepareStatement("UPDATE tb_lote SET F_ExiLot = F_ExiLot - ? WHERE F_IdLote = ? AND F_ExiLot >= ?");
                 PreparedStatement sumar = c.prepareStatement("UPDATE tb_lote SET F_ExiLot = F_ExiLot + ? WHERE F_IdLote = ?");
                 PreparedStatement nuevo = c.prepareStatement("INSERT INTO tb_lote (F_ClaPro, F_ClaLot, F_FecCad, F_ExiLot, F_FolLot, "
                         + "F_ClaOrg, F_Ubica, F_FecFab, F_Cb, F_ClaMar, F_Origen, F_ClaPrv, F_tarima, F_Proyecto, F_Modelo, F_IdEstatus) "
                         + "SELECT F_ClaPro, F_ClaLot, F_FecCad, ?, ?, F_ClaOrg, ?, F_FecFab, F_Cb, F_ClaMar, F_Origen, F_ClaPrv, "
                         + "F_tarima, ?, F_Modelo, F_IdEstatus FROM tb_lote WHERE F_IdLote = ?", Statement.RETURN_GENERATED_KEYS)) {
                for (Detalle d : r.detalle()) {
                    RedistribucionVarios.Lote l = d.lote();
                    salida.setInt(1, d.cantidad());
                    salida.setInt(2, l.idLote());
                    salida.setInt(3, d.cantidad());
                    if (salida.executeUpdate() != 1) {
                        throw ErrorBase.rechazo("No se guardó ninguna transferencia. " + etiqueta + " " + d.numero()
                                + ": el lote " + l.lote() + " ya no tiene las piezas.");
                    }
                    movimiento(kardex, documento, ReglasTransferencia.CONCEPTO_SALIDA, l, d.cantidad(), -1, l.folio(),
                            l.ubicacion(), usuario, d.motivo());
                    String llave = l.idLote() + "|" + d.proyecto() + "|" + d.destino();
                    int[] hecho = nuevos.get(llave);
                    if (hecho == null) {
                        int folio = Folios.siguienteLote(c);
                        nuevo.setInt(1, d.cantidad());
                        nuevo.setInt(2, folio);
                        nuevo.setString(3, d.destino());
                        nuevo.setInt(4, d.proyecto());
                        nuevo.setInt(5, l.idLote());
                        nuevo.executeUpdate();
                        int id;
                        try (ResultSet rs = nuevo.getGeneratedKeys()) {
                            rs.next();
                            id = rs.getInt(1);
                        }
                        hecho = new int[]{id, folio};
                        nuevos.put(llave, hecho);
                        folios.add(folio);
                    } else {
                        sumar.setInt(1, d.cantidad());
                        sumar.setInt(2, hecho[0]);
                        sumar.executeUpdate();
                    }
                    movimiento(kardex, documento, ReglasTransferencia.CONCEPTO_ENTRADA, l, d.cantidad(), 1, hecho[1],
                            d.destino(), usuario, d.motivo());
                }
            }
            c.commit();
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
        int piezas = r.detalle().stream().mapToInt(Detalle::cantidad).sum();
        return "Se aplicaron " + r.detalle().size() + (r.detalle().size() == 1 ? " transferencia" : " transferencias")
                + " (" + piezas + (piezas == 1 ? " pieza" : " piezas") + ") con el documento " + documento
                + (folios.size() == 1 ? ". Folio de lote nuevo: " : ". Folios de lote nuevos: ")
                + String.join(", ", folios.stream().map(String::valueOf).toList()) + ".";
    }

    private static void movimiento(PreparedStatement ps, int documento, int concepto, RedistribucionVarios.Lote l, int cantidad,
                                   int signo, int folio, String ubicacion, String usuario, String motivo) throws SQLException {
        ps.setString(1, String.valueOf(documento));
        ps.setInt(2, concepto);
        ps.setString(3, l.clave());
        ps.setInt(4, cantidad);
        ps.setInt(5, signo);
        ps.setInt(6, folio);
        ps.setString(7, ubicacion);
        ps.setInt(8, l.idLote());
        ps.setString(9, usuario);
        ps.setString(10, motivo);
        ps.executeUpdate();
    }

    /** Columna de tb_medica de cada proyecto (tb_proyectos.F_Campo), solo si es un nombre de columna válido. */
    static Map<Integer, String> campos(Connection c) throws SQLException {
        Map<Integer, String> r = new HashMap<>();
        for (Fila f : Consultas.lista(c, "SELECT F_Id, F_Campo FROM tb_proyectos")) {
            String campo = f.get(2);
            if (campo != null && campo.matches("F_[A-Za-z0-9_]{1,40}")) {
                r.put(f.entero(1), campo);
            }
        }
        return r;
    }

    /** ¿La clave está en el catálogo del proyecto (su columna de tb_medica vale 1)? Sin columna: no. */
    private static boolean enCatalogo(Connection c, String campo, String clave, Map<String, Boolean> cache) throws SQLException {
        if (campo == null) {
            return false;
        }
        String llave = campo + "|" + clave;
        Boolean r = cache.get(llave);
        if (r == null) {
            // El nombre de la columna viene de tb_proyectos y se validó con la expresión de campos(); la clave va como parámetro.
            List<Fila> f = Consultas.lista(c, "SELECT IFNULL(`" + campo + "`, 0) FROM tb_medica WHERE F_ClaPro = ?", clave);
            r = !f.isEmpty() && "1".equals(f.get(0).get(1));
            cache.put(llave, r);
        }
        return r;
    }
}
