/*
 * Document   : EditaPassword
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package Password;

import Correo.CorreoModiPass;
import conn.ConectionDB;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import modelos.Usuarios;

/**
 * Modifica Password usuarios
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class EditaPassword extends HttpServlet {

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
        PrintWriter out = response.getWriter();
        ConectionDB con = new ConectionDB();
        Usuarios usuario = new Usuarios();
        CorreoModiPass correo = new CorreoModiPass();
        PreparedStatement ps;
        ResultSet rs = null;
        String Consulta = "", Destino = "", accion = "", IdUsuario = "", Sts = "", Usuarios = "", StsActual = "";
        int Contar = 0;
        Destino = "/Password/Editapassword.jsp";
        accion = request.getParameter("action");
        if (accion == null) {
            accion = "";
        }
        // Quien no es superusuario, ADMINISTRADOR ni ADMIN ALMACEN solo cambia su propia contraseña y no el estatus.
        jakarta.servlet.http.HttpSession sesionPermiso = request.getSession(false);
        if (!mx.medalfa.sialss.seguridad.PoliticaSesion.esAdministrador(sesionPermiso)) {
            Object propio = sesionPermiso == null ? null : sesionPermiso.getAttribute("IdUsu");
            String pedido = request.getParameter("Id");
            if (accion.equals("ModificaSts") || accion.equals("ModificaArea") || propio == null || pedido == null
                    || !String.valueOf(propio).trim().equals(pedido.trim())) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Solo puede modificar su propio usuario.");
                return;
            }
        }
        try {
            con.conectar();
            if (accion.equals("Modifica")) {
                IdUsuario = request.getParameter("Id");
                Consulta = "SELECT F_IdUsu,F_Usu,F_Nombre,F_Apellido,F_ApellidoM,F_Correo,F_Status,F_Acceso,F_Area FROM tb_usuarios WHERE F_IdUsu=?;";
                ps = con.getConn().prepareStatement(Consulta);
                ps.setString(1, IdUsuario);
                rs = ps.executeQuery();
                while (rs.next()) {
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

                request.setAttribute("usuario", usuario);
                request.getRequestDispatcher(Destino).forward(request, response);
            }

            // Área del usuario de Almacén (solo administradores; el bloqueo de arriba ya lo impide a los demás).
            if (accion.equals("ModificaArea")) {
                IdUsuario = request.getParameter("Id");
                Integer area = mx.medalfa.sialss.usuarios.AreaUsuario.valida(con.getConn(), request.getParameter("Area"));
                if (area == null || IdUsuario == null || !IdUsuario.trim().matches("\\d+")) {
                    request.setAttribute("modificadoOk", "Seleccione un área válida.");
                } else {
                    ps = con.getConn().prepareStatement("UPDATE tb_usuarios SET F_Area=? WHERE F_IdUsu=? AND F_Acceso='ALMACEN'");
                    ps.setInt(1, area);
                    ps.setInt(2, Integer.parseInt(IdUsuario.trim()));
                    request.setAttribute("modificadoOk", ps.executeUpdate() > 0 ? "Usuario Modificado Área"
                            : "El área solo aplica a usuarios de Almacén.");
                }
                con.cierraConexion();
                request.getRequestDispatcher("/ListaUsuario?Accion=Listausuario").forward(request, response);
                return;
            }

            if (accion.equals("ModificaSts")) {
                IdUsuario = request.getParameter("Id");
                Usuarios = request.getParameter("Usuarios");
                StsActual = request.getParameter("StsActual");
                // Estatus elegido (A Activo, S Suspendido, B Baja, V Vacaciones, R Revisión). Sin él, el interruptor anterior.
                String nuevo = request.getParameter("estatus");
                if (!mx.medalfa.sialss.usuarios.EstatusUsuario.valido(nuevo)) {
                    nuevo = "on".equals(request.getParameter("stadoSwitch")) ? "A" : "S";
                }
                Sts = "A".equals(nuevo) ? "on" : "off";
                Consulta = "UPDATE tb_usuarios SET F_Status=? WHERE F_IdUsu=?;";
                ps = con.getConn().prepareStatement(Consulta);
                ps.setString(1, nuevo);
                ps.setString(2, IdUsuario);
                ps.execute();
                ps.clearParameters();
                if (!"A".equals(StsActual) && (Sts.equals("on"))) {
                    Consulta = "";
                    Consulta = "SELECT COUNT(F_id) FROM tb_usuariosuspendidos WHERE F_FechaAct = '0000-00-00' AND F_Usuario = ?;";
                    ps = con.getConn().prepareStatement(Consulta);
                    ps.setString(1, Usuarios);
                    //System.out.println("ContarUsuario" + ps);
                    rs = ps.executeQuery();
                    if (rs.next()) {
                        Contar = rs.getInt(1);
                    }

                    if (Contar > 0) {
                        ps.clearParameters();
                        Consulta = "";
                        Consulta = "UPDATE tb_usuariosuspendidos SET F_FechaAct = CURDATE() WHERE F_FechaAct = '0000-00-00' AND F_Usuario = ?;";
                        ps = con.getConn().prepareStatement(Consulta);
                        ps.setString(1, Usuarios);
                        //System.out.println("Actualizafechasusp" + ps);
                        ps.execute();
                        ps.clearParameters();
                        Consulta = "";
                        Consulta = "DELETE FROM tb_registroentradas WHERE F_Usu = ? AND F_Correcto=0;";
                        ps = con.getConn().prepareStatement(Consulta);
                        ps.setString(1, Usuarios);
                        //System.out.println("eliminareg" + ps);
                        ps.execute();

                    }
                }

                request.setAttribute("modificadoOk", "Usuario Modificado Estatus");
                request.getRequestDispatcher("/ListaUsuario?Accion=Listausuario").forward(request, response);
            }

            if (accion.equals("Actualizar")) {
                String Id = request.getParameter("Id");
                String Usu = request.getParameter("Usuarios");
                String Nombre = request.getParameter("Nombre");
                String ApellidoP = request.getParameter("ApellidoP");
                String ApellidoM = request.getParameter("ApellidoM");
                String Correo = request.getParameter("Correo");
                String pswd = request.getParameter("pswd");
                Consulta = "UPDATE tb_usuarios SET F_Pass=?,F_ApellidoM=?,F_Correo=? WHERE F_IdUsu=? AND F_Usu=?";
                ps = con.getConn().prepareStatement(Consulta);
                ps.setString(1, mx.medalfa.sialss.seguridad.Contrasena.cifrar(pswd));  // antes MD5(?); ahora PBKDF2 con sal
                ps.setString(2, ApellidoM);
                ps.setString(3, Correo);
                ps.setString(4, Id);
                ps.setString(5, Usu);
                System.out.println("Password.EditaPassword.processRequest()"+ps);
                ps.execute();
                //con.actualizar("UPDATE tb_usuario SET F_Pass=MD5('" + pswd + "'),F_ApellidoM='" + ApellidoM + "',F_Correo='" + Correo + "' WHERE F_IdUsu='" + Id + "' AND F_Usu='" + Usu + "';");
                //DESCOMENTAR CUANDO SE VALIDE LA CUENTA DE CORREO
//                correo.enviaCorreo(Correo, Usu, pswd);
                request.setAttribute("modificadoOk", "Usuario Modificado Password");
                request.getRequestDispatcher("/ListaUsuario?Accion=Listausuario").forward(request, response);
            }

            // Cambio de contraseña propio (a los 90 días): Almacén y, con tb_usuarios, también Compras.
            if (accion.equals("ActualizarPass") || accion.equals("ActualizarPassCompras")) {
                String pagina = accion.equals("ActualizarPassCompras") ? "EditaPasswordUsuarioCompras.jsp" : "EditaPasswordUsuario.jsp";
                String Id = request.getParameter("Id");
                // Solo la propia contraseña: el Id del formulario debe ser el de la sesión.
                Object idSesion = request.getSession().getAttribute("IdUsu");
                if (Id == null || idSesion == null || !Id.trim().equals(String.valueOf(idSesion).trim())) {
                    con.cierraConexion();
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Solo puede cambiar su propia contraseña.");
                    return;
                }
                String pswd = request.getParameter("pswd");
                String Correo = request.getParameter("Correo");
                String Usu = request.getParameter("Usuarios");
                Consulta = "SELECT F_Pass from tb_usuarios where F_IdUsu = ?";
                ps = con.getConn().prepareStatement(Consulta);
                ps.setString(1, Id);
                ResultSet comparaPassRs = ps.executeQuery();
                comparaPassRs.next();
                String actual = comparaPassRs.getString(1);
                if (mx.medalfa.sialss.seguridad.Contrasena.verificar(pswd, actual)) {
                    // La nueva contraseña es igual a la actual.
                    response.sendRedirect("Password/" + pagina + "?error=samePass");
                } else {
                    Consulta = "UPDATE tb_usuarios SET F_Pass=?, F_FecMod = curdate() WHERE F_IdUsu=?";
                    ps = con.getConn().prepareStatement(Consulta);
                    ps.setString(1, mx.medalfa.sialss.seguridad.Contrasena.cifrar(pswd));  // antes MD5(?); ahora PBKDF2 con sal
                    ps.setString(2, Id);
                    System.out.println("Password.EditaPassword.processRequest()" + ps);
                    ps.execute();
                    //con.actualizar("UPDATE tb_usuario SET F_Pass=MD5('" + pswd + "'),F_ApellidoM='" + ApellidoM + "',F_Correo='" + Correo + "' WHERE F_IdUsu='" + Id + "' AND F_Usu='" + Usu + "';");
                    correo.enviaCorreo(Correo, Usu, pswd);
                    request.setAttribute("modificadoOk", "Usuario Modificado Password");
                    request.getRequestDispatcher("/").forward(request, response);
                }
            }
            
            con.cierraConexion();

        } catch (SQLException ex) {
            Logger.getLogger(EditaPassword.class.getName()).log(Level.SEVERE, null, ex);
        }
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
