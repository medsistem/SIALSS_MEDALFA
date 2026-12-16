/*
 * Document   : RevisionEstadoLote
 * Created on : 16/12/2026
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package mx.medalfa.sialss.facturacion;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import mx.medalfa.sialss.dao.Consultas;
import mx.medalfa.sialss.dao.Fila;
import mx.medalfa.sialss.facturacion.ReglaRemision.Tipo;

/**
 * Última revisión del estado de los lotes al confirmar una remisión, antes de descontar existencia: el lote pudo pasar a
 * cuarentena o retiro después de apartarse. Cada método devuelve el motivo del rechazo, o null si todos se pueden surtir.
 * La regla por tipo de remisión es {@link ReglaRemision#estado}.
 */
public final class RevisionEstadoLote {

    /** El lote no se puede remisionar. Es SQLException para que la confirmación haga rollback como con cualquier otra falla. */
    public static final class LoteNoSurtible extends SQLException {

        private static final long serialVersionUID = 1L;

        public LoteNoSurtible(String motivo) {
            super(motivo);
        }
    }

    private static final int MAX_LOTES = 5;
    private static final String COLUMNAS = "SELECT DISTINCT l.F_ClaPro, l.F_ClaLot, IFNULL(e.F_Estatus, l.F_IdEstatus) FROM ";
    private static final String ESTATUS = " LEFT JOIN tb_estatus_lote e ON e.F_IdEstatus = l.F_IdEstatus ";

    private RevisionEstadoLote() {
    }

    /** Lanza {@link LoteNoSurtible} si hay motivo. */
    public static void exigir(String motivo) throws LoteNoSurtible {
        if (motivo != null) {
            throw new LoteNoSurtible(motivo);
        }
    }

    /** Un lote que se quiere agregar a la remisión manual. */
    public static String deLote(Connection c, String usuario, String idLote) throws SQLException {
        return motivo(c, "tb_lote l" + ESTATUS + "WHERE l.F_IdLote = ?", usuario, idLote);
    }

    /** Remisión manual: lo capturado por el usuario en tb_facttemp. */
    public static String deCaptura(Connection c, String usuario) throws SQLException {
        return motivo(c, "tb_facttemp f INNER JOIN tb_lote l ON l.F_IdLote = f.F_IdLot" + ESTATUS
                + "WHERE f.F_StsFact < 5 AND (f.F_IdFact, f.F_ClaCli) IN "
                + "(SELECT g.F_IdFact, g.F_ClaCli FROM tb_facttemp g WHERE g.F_StsFact = 3 AND g.F_User = ?)", usuario, usuario);
    }

    /** Remisión por lote: lo capturado por el usuario en tb_facttemplote para una unidad. */
    public static String deCapturaLote(Connection c, String usuario, String unidad) throws SQLException {
        return motivo(c, "tb_facttemplote f INNER JOIN tb_lote l ON l.F_IdLote = f.F_IdLot" + ESTATUS
                + "WHERE f.F_StsFact < 5 AND f.F_ClaCli = ? AND f.F_IdFact IN "
                + "(SELECT g.F_IdFact FROM tb_facttemplote g WHERE g.F_StsFact = 3 AND g.F_User = ? AND g.F_ClaCli = ?)",
                usuario, unidad, usuario, unidad);
    }

    /** Remisión por camión: los renglones elegidos (tb_facttemp.F_Id) de una captura. */
    public static String deRenglones(Connection c, String usuario, String idFact, String[] ids) throws SQLException {
        if (ids == null || ids.length == 0) {
            return null;
        }
        return motivo(c, "tb_facttemp f INNER JOIN tb_lote l ON l.F_IdLote = f.F_IdLot" + ESTATUS
                + "WHERE f.F_StsFact = 4 AND f.F_IdFact = ? AND f.F_Id IN (" + "?, ".repeat(ids.length - 1) + "?)",
                usuario, idFact, List.of(ids));
    }

    /** Remisión automática: lo apartado por el usuario en tb_facturatemp; {@code unidades} es la lista que ya usa la pantalla ('A','B'). */
    public static String deApartado(Connection c, String usuario, String unidades) throws SQLException {
        return motivo(c, "tb_facturatemp f INNER JOIN tb_lote l ON l.F_ClaPro = f.F_ClaPro AND l.F_FolLot = f.F_Lote "
                + "AND l.F_Ubica = f.F_Ubicacion AND l.F_Proyecto = f.F_Proyecto" + ESTATUS
                + "WHERE f.F_CantSur > 0 AND f.F_User = ? AND f.F_ClaCli IN (" + unidades + ")", usuario, usuario);
    }

    /** Modificar Folio: el lote con el que queda un renglón de una remisión ya hecha (tb_factura.F_IdFact). */
    public static String deRenglonFactura(Connection c, String usuario, String idFact) throws SQLException {
        return motivo(c, "tb_factura f INNER JOIN tb_lote l ON l.F_ClaPro = f.F_ClaPro AND l.F_FolLot = f.F_Lote "
                + "AND l.F_Ubica = f.F_Ubicacion" + ESTATUS + "WHERE f.F_IdFact = ?", usuario, idFact);
    }

    private static String motivo(Connection c, String desde, String usuario, Object... parametros) throws SQLException {
        Tipo t = ReglaRemision.deUsuario(c, usuario);
        List<String> lotes = new ArrayList<>();
        for (Fila f : Consultas.lista(c, COLUMNAS + desde + " AND NOT (" + ReglaRemision.estado(t, "l.") + ")", parametros)) {
            lotes.add(texto(f.get(1), f.get(2), f.get(3)));
        }
        return mensaje(lotes);
    }

    static String texto(String clave, String lote, String estado) {
        return "El lote " + lote + " de la clave " + clave + " está en " + estado;
    }

    /** Une los lotes en un solo aviso (los primeros {@value #MAX_LOTES}); null si no hay. */
    static String mensaje(List<String> lotes) {
        if (lotes.isEmpty()) {
            return null;
        }
        String s = String.join(". ", lotes.subList(0, Math.min(MAX_LOTES, lotes.size())));
        if (lotes.size() > MAX_LOTES) {
            s += ". Y " + (lotes.size() - MAX_LOTES) + " más";
        }
        return s + ". No se puede remisionar.";
    }
}
