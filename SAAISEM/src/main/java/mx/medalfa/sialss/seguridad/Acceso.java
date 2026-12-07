/*
 * Document   : Acceso
 * Created on : 12/11/2026
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package mx.medalfa.sialss.seguridad;

import java.util.Set;

/**
 * Cada entrada al sistema con su pantalla de inicio de sesión. Desde el 30/11/2026 todos los usuarios están en
 * tb_usuarios (despliegue/usuarios_unificar.sql), una fila por usuario y acceso: F_Acceso = {@link #usuarios}
 * ('ALMACEN' para Almacén y Auditoría, 'COMPRAS' para Compras). Tabla y filtro son fijos (no vienen del usuario),
 * por eso se pueden poner en el SQL; usar siempre {@link #condicion()} al buscar por nombre de usuario.
 */
public enum Acceso {

    /** indexalmacen.jsp → servlet /login */
    ALMACEN("ALMACEN", "indexalmacen.jsp", "main_menu.jsp", true),
    /** indexCompras.jsp e indexMedalfa.jsp → servlet loginISEM */
    COMPRAS("COMPRAS", "indexCompras.jsp", "main_menuCompras.jsp", false),
    /**
     * indexAuditoria.jsp → servlet /LoginAuditoria. Usuarios de Almacén (F_Acceso 'ALMACEN', así que
     * los intentos fallidos y la sesión única cuentan junto con Almacén); solo entran los perfiles
     * 28 AUDITORIA, 1 ADMINISTRADOR y 100 SUPERUSUARIO.
     */
    AUDITORIA("ALMACEN", "indexAuditoria.jsp", "main_menuAuditoria.jsp", true, "28", "1", "100");

    /** Tabla única de usuarios. */
    public static final String TABLA_USUARIOS = "tb_usuarios";

    public final String tabla = TABLA_USUARIOS;
    /** Valor de tb_usuarios.F_Acceso de los usuarios de este acceso. */
    public final String usuarios;
    public final String paginaLogin;
    /** Menú principal de este acceso (logotipo de la barra y regreso tras desbloquear). */
    public final String menu;
    /** Solo los usuarios de Almacén llevan además el registro en tb_usuariosuspendidos y la columna F_Area. */
    public final boolean registroSuspension;
    /** Perfiles (F_TipUsu) que pueden entrar; vacío = todos. */
    public final Set<String> perfiles;

    Acceso(String usuarios, String paginaLogin, String menu, boolean registroSuspension, String... perfiles) {
        this.usuarios = usuarios;
        this.paginaLogin = paginaLogin;
        this.menu = menu;
        this.registroSuspension = registroSuspension;
        this.perfiles = Set.of(perfiles);
    }

    /** ¿Puede entrar por este acceso un usuario con este perfil? */
    public boolean permitePerfil(String perfil) {
        return perfiles.isEmpty() || (perfil != null && perfiles.contains(perfil.trim()));
    }

    /** Filtro SQL (constante) de los usuarios de este acceso en tb_usuarios: {@code F_Acceso = 'ALMACEN'}. */
    public String condicion() {
        return "F_Acceso = '" + usuarios + "'";
    }

    /** Usuarios de Almacén (Almacén y Auditoría): perfiles suspendibles en "Perfiles de usuario". */
    public boolean usaTbUsuario() {
        return "ALMACEN".equals(usuarios);
    }
}
