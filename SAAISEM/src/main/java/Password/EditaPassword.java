/*
 * Document   : EditaPassword
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package Password;

import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.sql.Connection;
import modelos.Usuarios;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.seguridad.Acceso;
import mx.medalfa.sialss.seguridad.Contrasena;
import mx.medalfa.sialss.seguridad.PoliticaSesion;
import mx.medalfa.sialss.usuarios.AreaUsuario;
import mx.medalfa.sialss.usuarios.EstatusUsuario;

/**
 * Edición de usuarios (ListaUsuario.jsp y Editapassword.jsp): contraseña y correo, estatus y área. Un administrador no
 * modifica a los perfiles 1 y 100, que son solo del superusuario; los demás solo cambian su propia contraseña. Lo que
 * cambia datos entra solo por POST.
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class EditaPassword extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(EditaPassword.class.getName());
    private static final String LISTA = "/ListaUsuario?Accion=Listausuario";
    /** Acciones que modifican a un usuario: solo por POST. "Modifica" solo abre la pantalla y sí llega por GET. */
    private static final Set<String> CAMBIOS = Set.of("Actualizar", "ModificaSts", "ModificaArea");
    /** Cambio de la propia contraseña (pantalla de cambio a los 90 días): también solo por POST. */
    private static final Set<String> CAMBIO_PROPIO = Set.of("ActualizarPass", "ActualizarPassCompras");

    /** Usuario que se va a modificar, leído de la base (no de los campos ocultos del formulario). */
    private record Destino(int id, String usuario, String perfil, String estatus) {
    }

    /**
     * Processes requests for both HTTP <code>GET</code> and <code>POST</code>
     * methods.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
        String accion = request.getParameter("action");
        if (accion == null) {
            accion = "";
        }
        // Por GET la contraseña quedaría en la dirección y en el registro de accesos, y el filtro no revisa el origen.
        if (soloPost(accion) && !"POST".equals(request.getMethod())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        // Quien no es superusuario, ADMINISTRADOR ni ADMIN ALMACEN solo cambia su propia contraseña y no el estatus.
        HttpSession sesion = request.getSession(false);
        String pedido = request.getParameter("Id");
        if (!PoliticaSesion.esAdministrador(sesion)
                && (accion.equals("ModificaSts") || accion.equals("ModificaArea") || !esPropio(sesion, pedido))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Solo puede modificar su propio usuario.");
            return;
        }
        // Cambio de contraseña propio (a los 90 días), de Almacén, Auditoría y Compras.
        if (CAMBIO_PROPIO.contains(accion)) {
            cambiarPropia(request, response);
            return;
        }
        try {
            if (accion.equals("Modifica")) {
                mostrar(request, response, pedido);
            } else if (CAMBIOS.contains(accion)) {
                modificar(request, response, sesion, accion, pedido);
            } else {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Acción no válida.");
            }
        } catch (SQLException ex) {
            throw new ServletException("EditaPassword: " + accion, ex);
        }
    }

    /** Acciones que guardan algo: por GET se rechazan (405). */
    static boolean soloPost(String accion) {
        return CAMBIOS.contains(accion) || CAMBIO_PROPIO.contains(accion);
    }

    /** ¿El Id pedido es el del usuario de la sesión? */
    private static boolean esPropio(HttpSession sesion, String id) {
        Object propio = sesion == null ? null : sesion.getAttribute("IdUsu");
        return propio != null && id != null && String.valueOf(propio).trim().equals(id.trim());
    }

    /**
     * ¿La sesión puede hacer ese cambio al usuario {@code id}, que tiene el perfil {@code perfil}? Su propia contraseña,
     * siempre; lo demás, según {@link PoliticaSesion#puedeAdministrarPerfil}.
     */
    static boolean permitido(HttpSession sesion, String accion, String id, String perfil) {
        return (accion.equals("Actualizar") && esPropio(sesion, id))
                || PoliticaSesion.puedeAdministrarPerfil(sesion, perfil);
    }

    /** Pantalla "Editar Usuario" con los datos guardados. */
    private void mostrar(HttpServletRequest request, HttpServletResponse response, String id)
            throws SQLException, ServletException, IOException {
        Usuarios usuario = new Usuarios();
        try (Connection c = BaseDatos.GENERAL.conexion();
             PreparedStatement ps = c.prepareStatement("SELECT F_IdUsu, F_Usu, F_Nombre, F_Apellido, F_ApellidoM, F_Correo, "
                     + "F_Status, F_Acceso, F_Area FROM tb_usuarios WHERE F_IdUsu = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    usuario.setId(rs.getString(1));
                    usuario.setUsuario(rs.getString(2));
                    usuario.setNombre(rs.getString(3));
                    usuario.setApaterno(rs.getString(4));
                    usuario.setAmaterno(rs.getString(5));
                    usuario.setCorreo(rs.getString(6));
                    usuario.setSts(rs.getString(7));
                    usuario.setAcceso(rs.getString(8));
                    usuario.setArea(rs.getString(9));
                }
            }
        }
        // Si se rechazó la contraseña, se conserva el correo que se había escrito.
        if (request.getAttribute("errorUsuario") != null && request.getParameter("Correo") != null) {
            usuario.setCorreo(request.getParameter("Correo"));
        }
        request.setAttribute("usuario", usuario);
        request.getRequestDispatcher("/Password/Editapassword.jsp").forward(request, response);
    }

    private void modificar(HttpServletRequest request, HttpServletResponse response, HttpSession sesion, String accion,
            String pedido) throws SQLException, ServletException, IOException {
        // Solo dígitos: la base tomaría "9abc" como 9.
        if (pedido == null || !pedido.trim().matches("\\d{1,9}")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Usuario no válido.");
            return;
        }
        String mensaje = null;
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            Destino destino = buscar(c, Integer.parseInt(pedido.trim()));
            if (destino == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "El usuario no existe.");
                return;
            }
            if (!permitido(sesion, accion, pedido, destino.perfil())) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Solo el superusuario puede modificar a ese usuario.");
                return;
            }
            switch (accion) {
                case "ModificaArea" -> mensaje = cambiarArea(c, destino, request.getParameter("Area"));
                case "ModificaSts" -> mensaje = cambiarEstatus(c, destino, request);
                default -> {
                    if (!destino.usuario().equals(request.getParameter("Usuarios"))) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND, "El usuario no existe.");
                        return;
                    }
                    if (Contrasena.cumpleReglas(request.getParameter("pswd"))) {
                        mensaje = cambiarContrasena(c, destino, request, esPropio(sesion, pedido));
                    }
                }
            }
        }
        // Ya con la conexión cerrada: la pantalla a la que se pasa abre la suya.
        if (mensaje == null) {
            request.setAttribute("errorUsuario", "No se guardó. La contraseña debe tener de " + Contrasena.MINIMO + " a "
                    + Contrasena.MAXIMO + " caracteres, con una letra mayúscula y un número.");
            mostrar(request, response, pedido);
            return;
        }
        request.setAttribute("modificadoOk", mensaje);
        request.getRequestDispatcher(LISTA).forward(request, response);
    }

    private static Destino buscar(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT F_Usu, F_TipUsu, F_Status FROM tb_usuarios WHERE F_IdUsu = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Destino(id, rs.getString(1), rs.getString(2), rs.getString(3)) : null;
            }
        }
    }

    /** Área (tb_area) del usuario de Almacén. */
    private static String cambiarArea(Connection c, Destino destino, String valor) throws SQLException {
        Integer area = AreaUsuario.valida(c, valor);
        if (area == null) {
            return "Seleccione un área válida.";
        }
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE tb_usuarios SET F_Area = ? WHERE F_IdUsu = ? AND F_Acceso = 'ALMACEN'")) {
            ps.setInt(1, area);
            ps.setInt(2, destino.id());
            return ps.executeUpdate() > 0 ? "Usuario Modificado Área" : "El área solo aplica a usuarios de Almacén.";
        }
    }

    /** Estatus elegido (A Activo, S Suspendido, B Baja, V Vacaciones, R Revisión). Sin él, el interruptor anterior. */
    private static String cambiarEstatus(Connection c, Destino destino, HttpServletRequest request) throws SQLException {
        String nuevo = request.getParameter("estatus");
        if (!EstatusUsuario.valido(nuevo)) {
            nuevo = "on".equals(request.getParameter("stadoSwitch")) ? EstatusUsuario.ACTIVO : EstatusUsuario.SUSPENDIDO;
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE tb_usuarios SET F_Status = ? WHERE F_IdUsu = ?")) {
            ps.setString(1, nuevo);
            ps.setInt(2, destino.id());
            ps.executeUpdate();
        }
        // Al reactivarlo se cierra su suspensión y se limpian sus intentos fallidos.
        if (EstatusUsuario.ACTIVO.equals(nuevo) && !EstatusUsuario.ACTIVO.equals(destino.estatus())) {
            int suspensiones;
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_usuariosuspendidos SET F_FechaAct = CURDATE() "
                    + "WHERE F_FechaAct = '0000-00-00' AND F_Usuario = ?")) {
                ps.setString(1, destino.usuario());
                suspensiones = ps.executeUpdate();
            }
            if (suspensiones > 0) {
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM tb_registroentradas WHERE F_Usu = ? AND F_Correcto = 0")) {
                    ps.setString(1, destino.usuario());
                    ps.executeUpdate();
                }
            }
        }
        return "Usuario Modificado Estatus";
    }

    /**
     * Contraseña puesta desde Editar Usuario. Si es la propia, cuenta como cambio de hoy; si la puso un administrador,
     * F_FecMod queda nula y el usuario debe cambiarla al entrar ({@link PoliticaSesion#contrasenaCaducada}).
     */
    private static String cambiarContrasena(Connection c, Destino destino, HttpServletRequest request, boolean propia)
            throws SQLException {
        // No escribir esta consulta en el log: lleva el hash de la contraseña.
        try (PreparedStatement ps = c.prepareStatement("UPDATE tb_usuarios SET F_Pass = ?, F_ApellidoM = ?, F_Correo = ?, "
                + "F_FecMod = " + PoliticaSesion.FEC_MOD_SQL + " WHERE F_IdUsu = ?")) {
            ps.setString(1, Contrasena.cifrar(request.getParameter("pswd")));
            ps.setString(2, request.getParameter("ApellidoM"));
            ps.setString(3, request.getParameter("Correo"));
            ps.setBoolean(4, propia);
            ps.setInt(5, destino.id());
            ps.executeUpdate();
        }
        return "Usuario Modificado Password";
    }

    /** Guarda la contraseña nueva del usuario de la sesión, cierra la sesión y regresa al login para entrar con ella. */
    private void cambiarPropia(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession sesion = request.getSession(false);
        Acceso acceso = PoliticaSesion.acceso(sesion);
        Object propio = sesion == null ? null : sesion.getAttribute("IdUsu");
        String id = request.getParameter("Id");
        if (acceso == null || id == null || propio == null || !id.trim().equals(String.valueOf(propio).trim())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Solo puede cambiar su propia contraseña.");
            return;
        }
        String pagina = request.getContextPath() + "/" + PoliticaSesion.paginaCambio(acceso) + "?error=";
        String nueva = request.getParameter("pswd");
        if (!Contrasena.cumpleReglas(nueva)) {
            response.sendRedirect(pagina + "reglas");
            return;
        }
        if (!nueva.equals(request.getParameter("pswd2"))) {
            response.sendRedirect(pagina + "distinta");
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            String actual = null;
            try (PreparedStatement ps = c.prepareStatement("SELECT F_Pass FROM tb_usuarios WHERE F_IdUsu = ?")) {
                ps.setString(1, id.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        actual = rs.getString(1);
                    }
                }
            }
            if (Contrasena.verificar(nueva, actual)) {
                response.sendRedirect(pagina + "samePass");
                return;
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_usuarios SET F_Pass = ?, F_FecMod = CURDATE() WHERE F_IdUsu = ?")) {
                ps.setString(1, Contrasena.cifrar(nueva));
                ps.setString(2, id.trim());
                if (ps.executeUpdate() != 1) {
                    response.sendRedirect(pagina + "base");
                    return;
                }
            }
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "No se pudo cambiar la contraseña", ex);
            response.sendRedirect(pagina + "base");
            return;
        }
        sesion.invalidate();
        request.getSession(true).setAttribute("mensajeOk", "Su contraseña se actualizó. Inicie sesión con la nueva.");
        response.sendRedirect(request.getContextPath() + "/" + acceso.paginaLogin);
    }

    // <editor-fold defaultstate="collapsed" desc="HttpServlet methods. Click on the + sign on the left to edit the code.">
    /**
     * Handles the HTTP <code>GET</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Handles the HTTP <code>POST</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Returns a short description of the servlet.
     *
     * @return a String containing servlet description
     */
    @Override
    public String getServletInfo() {
        return "Short description";
    }// </editor-fold>

}
