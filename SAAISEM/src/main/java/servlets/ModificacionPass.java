/*
 * Document   : ModificacionPass
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 21/12/2026
 */
package servlets;

import Correo.CorreoModiPass;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.medalfa.sialss.config.BaseDatos;
import mx.medalfa.sialss.seguridad.Contrasena;
import mx.medalfa.sialss.seguridad.Entrada;
import mx.medalfa.sialss.seguridad.PoliticaSesion;
import mx.medalfa.sialss.usuarios.AreaUsuario;
import mx.medalfa.sialss.usuarios.PerfilDao;

/**
 * Alta de usuarios (NuevoUsuario.jsp) y cambio de contraseña y correo de otro usuario (Buscar y Actualizar). Todo es
 * solo para administradores y solo por POST.
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class ModificacionPass extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ModificacionPass.class.getName());
    private static final String JURISDICCIONES = "1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19";
    private static final String CORREO_VALIDO
            = "^[_A-Za-z0-9-]+(\\.[_A-Za-z0-9-]+)*@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*(\\.[_A-Za-z0-9-]+)";

    /** Por GET las contraseñas quedarían en la dirección y en el registro de accesos, y el filtro no revisa el origen. */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession sesion = request.getSession(false);
        if (!PoliticaSesion.esAdministrador(sesion)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Solo un administrador puede crear o modificar usuarios.");
            return;
        }
        // Otras pantallas todavía arman SQL con estos datos: no se guardan con signos de SQL.
        if (Entrada.revisarTodos(request) != null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Hay un dato con caracteres no válidos.");
            return;
        }
        String accion = request.getParameter("action");
        try {
            if ("Buscar".equals(accion)) {
                buscar(request, response, sesion);
            } else if ("Actualizar".equals(accion)) {
                actualizar(request, response, sesion);
            } else if ("AltaUsuario".equals(accion)) {
                alta(request, response, sesion);
            } else {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Acción no válida.");
            }
        } catch (SQLException e) {
            throw new ServletException("ModificacionPass: " + accion, e);
        }
    }

    private void buscar(HttpServletRequest request, HttpServletResponse response, HttpSession sesion)
            throws SQLException, IOException {
        String id = request.getParameter("usuario");
        String[] datos = {"", "", "", "", ""};
        try (Connection c = BaseDatos.GENERAL.conexion();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT F_Nombre, F_Apellido, F_ApellidoM, F_Correo, F_Usu FROM tb_usuarios WHERE F_IdUsu = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    for (int i = 0; i < datos.length; i++) {
                        datos[i] = rs.getString(i + 1);
                    }
                }
            }
        }
        sesion.setAttribute("F_Nombre", datos[0]);
        sesion.setAttribute("F_Apellido", datos[1]);
        sesion.setAttribute("F_ApellidoM", datos[2]);
        sesion.setAttribute("F_Correo", datos[3]);
        sesion.setAttribute("F_Id", id);
        sesion.setAttribute("F_Usu", datos[4]);
        response.sendRedirect("CambioContra.jsp");
    }

    private void actualizar(HttpServletRequest request, HttpServletResponse response, HttpSession sesion)
            throws SQLException, IOException {
        String id = request.getParameter("Id");
        String usuario = request.getParameter("Usu");
        String correo = request.getParameter("Correo");
        String contrasena = request.getParameter("pswd");
        if (vacio(id) || vacio(usuario) || vacio(correo) || vacio(contrasena)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Faltan datos del usuario.");
            return;
        }
        try (Connection c = BaseDatos.GENERAL.conexion()) {
            String perfil;
            try (PreparedStatement ps = c.prepareStatement("SELECT F_TipUsu FROM tb_usuarios WHERE F_IdUsu = ? AND F_Usu = ?")) {
                ps.setString(1, id);
                ps.setString(2, usuario);
                try (ResultSet rs = ps.executeQuery()) {
                    perfil = rs.next() ? rs.getString(1) : null;
                }
            }
            if (perfil == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "El usuario no existe.");
                return;
            }
            if (!PoliticaSesion.puedeAdministrarPerfil(sesion, perfil)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Solo el superusuario puede modificar a ese usuario.");
                return;
            }
            // Puesta por un administrador: F_FecMod nula, el usuario la cambia al entrar. La propia cuenta como de hoy.
            Object propio = sesion == null ? null : sesion.getAttribute("IdUsu");
            boolean propia = propio != null && String.valueOf(propio).trim().equals(id.trim());
            try (PreparedStatement ps = c.prepareStatement("UPDATE tb_usuarios SET F_Pass = ?, F_ApellidoM = ?, F_Correo = ?, "
                    + "F_FecMod = " + PoliticaSesion.FEC_MOD_SQL + " WHERE F_IdUsu = ? AND F_Usu = ?")) {
                ps.setString(1, Contrasena.cifrar(contrasena));
                ps.setString(2, texto(request, "ApellidoM"));
                ps.setString(3, correo);
                ps.setBoolean(4, propia);
                ps.setString(5, id);
                ps.setString(6, usuario);
                ps.executeUpdate();
            }
        }
        new CorreoModiPass().enviaCorreo(correo, usuario);
        response.sendRedirect("CambioContra.jsp");
    }

    private void alta(HttpServletRequest request, HttpServletResponse response, HttpSession sesion)
            throws ServletException, IOException {
        String nombre = texto(request, "Nombre");
        String apellidoP = texto(request, "ApellidoP");
        String apellidoM = texto(request, "ApellidoM");
        String correo = texto(request, "Correo");
        String usuario = texto(request, "Usuario");
        String perfil = texto(request, "TipUsuario");
        String proyecto = texto(request, "ListProyect");
        String contrasena = request.getParameter("pswd");

        if (nombre.isEmpty() || apellidoP.isEmpty() || apellidoM.isEmpty() || proyecto.isEmpty() || vacio(contrasena)
                || !perfil.matches("\\d{1,9}")) {
            rechazar(request, response, "Faltan datos por ingresar.");
            return;
        }
        if (!usuario.matches("[A-Za-z0-9._-]{1,60}")) {
            rechazar(request, response, "El usuario solo admite letras, números, punto, guion y guion bajo (máximo 60).");
            return;
        }
        if (!correo.matches(CORREO_VALIDO)) {
            rechazar(request, response, "El correo no es válido.");
            return;
        }
        // Perfiles 13, 14 y 15 son de Compras; los demás, de Almacén (el mismo usuario puede estar en los dos).
        boolean compras = perfil.equals("13") || perfil.equals("14") || perfil.equals("15");
        String acceso = compras ? "COMPRAS" : "ALMACEN";

        try (Connection c = BaseDatos.GENERAL.conexion()) {
            // Los perfiles 1 y 100 solo los asigna el superusuario, y nunca un perfil suspendido.
            if (!PoliticaSesion.puedeAdministrarPerfil(sesion, perfil) || PerfilDao.suspendido(c, perfil)) {
                rechazar(request, response, "No tiene permiso para crear usuarios con ese perfil.");
                return;
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM tb_usuarios WHERE F_Acceso = ? AND F_Usu = ?")) {
                ps.setString(1, acceso);
                ps.setString(2, usuario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        rechazar(request, response, "Ese usuario ya existe. Elija otro nombre de usuario.");
                        return;
                    }
                }
            }
            // Área elegida (tb_area); si no viene o no existe, la de quien da de alta; si tampoco tiene, queda sin área.
            Integer area = null;
            if (!compras) {
                area = AreaUsuario.valida(c, request.getParameter("Area"));
                if (area == null) {
                    area = AreaUsuario.valida(c, (String) sesion.getAttribute("Area"));
                }
            }
            // F_FecMod nula = nunca la ha cambiado: en su primer acceso el sistema lo obliga a cambiar la
            // contraseña que le entregó en persona el administrador (PoliticaSesion.contrasenaCaducada).
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO tb_usuarios (F_Acceso, F_Usu, F_Pass, F_Nombre, F_Apellido, F_ApellidoM, F_Status, F_TipUsu, "
                    + "F_Juris, F_Correo, F_Area, F_Proyecto, F_FecMod) VALUES (?, ?, ?, ?, ?, ?, 'A', ?, ?, ?, ?, ?, NULL)")) {
                ps.setString(1, acceso);
                ps.setString(2, usuario);
                ps.setString(3, Contrasena.cifrar(contrasena));
                ps.setString(4, usuario);
                ps.setString(5, nombre + " " + apellidoP);
                ps.setString(6, apellidoM);
                ps.setInt(7, Integer.parseInt(perfil));
                ps.setString(8, compras ? "" : JURISDICCIONES);
                ps.setString(9, correo);
                ps.setObject(10, area, Types.INTEGER);
                ps.setString(11, proyecto);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            // Sin el SQL ni sus datos: la consulta lleva el hash de la contraseña.
            LOG.log(Level.SEVERE, "No se creó el usuario " + usuario, e);
            rechazar(request, response, "No se pudo crear el usuario. Revise los datos e intente de nuevo; "
                    + "si continúa, comuníquese con el administrador del sistema.");
            return;
        }
        new CorreoModiPass().NuevoUsuario(correo, usuario);
        response.sendRedirect("NuevoUsuario.jsp?creado=1");
    }

    /** Regresa a la pantalla de alta con el motivo y lo capturado (menos la contraseña). */
    private static void rechazar(HttpServletRequest request, HttpServletResponse response, String motivo)
            throws ServletException, IOException {
        request.setAttribute("errorAlta", motivo);
        request.getRequestDispatcher("/NuevoUsuario.jsp").forward(request, response);
    }

    private static String texto(HttpServletRequest request, String nombre) {
        String v = request.getParameter(nombre);
        return v == null ? "" : v.trim();
    }

    private static boolean vacio(String v) {
        return v == null || v.isBlank();
    }

    /**
     * Descripción del servlet.
     *
     * @return descripción del servlet
     */
    @Override
    public String getServletInfo() {
        return "Alta de usuarios y cambio de contraseña";
    }

}
