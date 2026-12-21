/*
 * Document   : PermisosUsuario
 * Created on : 07/12/2026
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package mx.medalfa.sialss.config;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Permisos especiales por usuario, en la base y no en el código (tablas tb_permiso y tb_permiso_usuario, script
 * despliegue/permisos_usuario.sql). Un permiso es un código de tb_permiso; el usuario lo tiene si hay un renglón activo
 * en tb_permiso_usuario con su F_Usu (lo que la sesión guarda en "nombre").
 * <p>
 * Si las tablas no existen (falta correr el script) nadie tiene permisos especiales: se registra en el log y las
 * pantallas siguen funcionando con las reglas generales.
 */
public final class PermisosUsuario {

    /** Mover lo que está en ACOPIO o con origen 14 (antes, lista fija en ReglasRedistribucion y en los JSP de hh). */
    public static final String REDIST_ACOPIO = "REDIST_ACOPIO";
    /** Mover desde y hacia conciliación y las ubicaciones "AT" (antes, lista fija en el código). */
    public static final String REDIST_CONCILIACION = "REDIST_CONCILIACION";
    /** Autorizar los ajustes del inventario físico y cíclico (despliegue/inventario_fisico.sql). */
    public static final String INV_AUTORIZA_AJUSTE = "INV_AUTORIZA_AJUSTE";
    /** Devoluciones: se registran como concepto 4 (cancelación por salida) y no 5 (antes, lista fija en ConsultaDevoDaoImpl). */
    public static final String DEVO_CANCELACION = "DEVO_CANCELACION";
    /** Modificar Folio: se registra como concepto 4 y no 5 (antes, lista fija en ConsultaModificafolioDaoImpl). */
    public static final String MODFOLIO_CANCELACION = "MODFOLIO_CANCELACION";
    /** Entrar a Devoluciones de facturas sin ser perfil 1 (antes, lista fija en devolucionesFacturas.jsp). */
    public static final String DEVO_FACTURAS = "DEVO_FACTURAS";
    /** Botón de devolución global en Reimpresión de remisiones (antes, lista fija en reimp_factura.jsp). */
    public static final String DEVOLUCION_GLOBAL = "DEVOLUCION_GLOBAL";
    /** Botón "Abrir" de una clave recibida en Órdenes de compra, además del perfil 11 (antes, lista en ordenesCompra.jsp). */
    public static final String OC_ABRIR_CLAVE = "OC_ABRIR_CLAVE";
    /** Ubicaciones › Consultas (perfil 3): búsquedas que incluyen las ubicaciones CH (antes, lista en Consultas.jsp). */
    public static final String UBICA_CONSULTA_CH = "UBICA_CONSULTA_CH";

    private static final Logger LOG = Logger.getLogger(PermisosUsuario.class.getName());
    private static final String SQL = "SELECT pu.F_Permiso FROM tb_permiso_usuario pu "
            + "JOIN tb_permiso p ON p.F_Permiso = pu.F_Permiso AND p.F_Activo = 1 "
            + "WHERE pu.F_Usu = ? AND pu.F_Activo = 1";

    private PermisosUsuario() {
    }

    /** Permisos activos del usuario, con una conexión abierta (dentro de una transacción, por ejemplo). */
    public static Set<String> de(Connection c, String usuario) throws SQLException {
        Set<String> permisos = new LinkedHashSet<>();
        if (usuario == null || usuario.isBlank()) {
            return permisos;
        }
        try (PreparedStatement ps = c.prepareStatement(SQL)) {
            ps.setString(1, usuario.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    permisos.add(rs.getString(1));
                }
            }
        } catch (SQLException e) {
            if (!"42S02".equals(e.getSQLState())) {
                throw e;
            }
            LOG.log(Level.SEVERE, "Faltan las tablas de permisos: correr despliegue/permisos_usuario.sql", e);
        }
        return permisos;
    }

    /** Para los JSP: abre su propia conexión. Ante un error de base responde que no (nunca da permiso de más). */
    public static boolean tiene(String usuario, String permiso) {
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            return de(c, usuario).contains(permiso);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudieron leer los permisos de " + usuario, e);
            return false;
        }
    }
}
