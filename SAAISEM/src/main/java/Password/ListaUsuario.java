/*
 * Document   : ListaUsuario
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 16/12/2026
 */
package Password;

import conn.ConectionDB;
import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import modelos.Usuarios;

/**
 * Muestra listado de usuarios de ingreso al sistema
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class ListaUsuario extends HttpServlet {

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
        ConectionDB con = new ConectionDB();
        List<Usuarios> listaUsuario = new ArrayList<Usuarios>();
        Usuarios usuario;
        PreparedStatement ps;
        ResultSet rs;
        String Consulta;
        HttpSession sesion = request.getSession(true);
        String Accion = request.getParameter("Accion");
        String usua = (String) sesion.getAttribute("nombre");
        String tipo = (String) sesion.getAttribute("Tipo");
        String IdUsu = (String) sesion.getAttribute("IdUsu");
        String Usuario = (String) sesion.getAttribute("Usuario");
        System.out.println("tipo: "+tipo);

        try {
            con.conectar();
            if (Accion.equals("Listausuario")) {
                // Solo superusuario, ADMINISTRADOR y ADMIN ALMACEN ven a todos; los demás, solo su propio usuario.
                if (!mx.medalfa.sialss.seguridad.PoliticaSesion.esAdministrador(sesion)) {
                     Consulta = "SELECT U.F_IdUsu,U.F_Usu,U.F_Nombre,U.F_Apellido,U.F_ApellidoM,U.F_Correo,U.F_Status,U.F_Acceso,IFNULL(A.F_DesArea,'') FROM tb_usuarios U LEFT JOIN tb_area A ON A.F_IdArea = U.F_Area where U.F_IdUsu = "+ Integer.parseInt(String.valueOf(IdUsu).trim()) +";";
                } else {
                     Consulta = "SELECT U.F_IdUsu,U.F_Usu,U.F_Nombre,U.F_Apellido,U.F_ApellidoM,U.F_Correo,U.F_Status,U.F_Acceso,IFNULL(A.F_DesArea,'') FROM tb_usuarios U LEFT JOIN tb_area A ON A.F_IdArea = U.F_Area ORDER BY U.F_Acceso, U.F_Usu;";
                }
               
                ps = con.actual().prepareStatement(Consulta);
                rs = ps.executeQuery();
                while (rs.next()) {
                    usuario = new Usuarios();
                    usuario.setId(rs.getString(1));
                    usuario.setUsuario(rs.getString(2));
                    usuario.setNombre(rs.getString(3));
                    usuario.setApaterno(rs.getString(4));
                    usuario.setAmaterno(rs.getString(5));
                    usuario.setCorreo(rs.getString(6));
                    usuario.setSts(rs.getString(7));
                    usuario.setAcceso(rs.getString(8));
                    usuario.setAreaDescripcion(rs.getString(9));
                    listaUsuario.add(usuario);
                }
                request.setAttribute("listaUsuario", listaUsuario);
                request.getRequestDispatcher("/Password/ListaUsuario.jsp").forward(request, response);

            } else if (Accion.equals("ListaSuspendido")) {
                Consulta = "SELECT US.F_id, CONCAT( U.F_Nombre, ' ', U.F_Apellido, ' ', F_ApellidoM ) AS F_Nombre, DATE_FORMAT(US.F_FechaSusp, '%d/%m/%Y') AS F_FechaSusp, DATE_FORMAT(US.F_FechaAct, '%d/%m/%Y') AS F_FechaAct FROM tb_usuariosuspendidos US INNER JOIN tb_usuarios U ON US.F_Usuario = U.F_Usu AND U.F_Acceso = 'ALMACEN';";
                ps = con.actual().prepareStatement(Consulta);
                rs = ps.executeQuery();
                while (rs.next()) {
                    usuario = new Usuarios();
                    usuario.setId(rs.getString(1));
                    usuario.setNombre(rs.getString(2));
                    usuario.setFechasusp(rs.getString(3));
                    usuario.setFechaact(rs.getString(4));
                    listaUsuario.add(usuario);
                }
                request.setAttribute("listaUsuario", listaUsuario);
                request.getRequestDispatcher("/Password/UsuarioSuspendido.jsp").forward(request, response);
            }
        } catch (SQLException ex) {
            Logger.getLogger(ListaUsuario.class.getName()).log(Level.SEVERE, null, ex);
        } finally {
            con.cierraSegura();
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
